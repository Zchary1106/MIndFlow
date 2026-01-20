from fastapi import FastAPI, HTTPException, status
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import StreamingResponse
from pydantic import BaseModel, Field
from typing import Optional, Literal, AsyncGenerator
import anthropic
import openai
from openai import AzureOpenAI
import google.generativeai as genai
import os
import uvicorn
import logging
import time
import json
import asyncio

# Configure logging
logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

app = FastAPI(
    title="Enterprise AI LLM Service",
    description="Large Language Model service supporting multiple AI providers (Claude, OpenAI, Azure OpenAI, Gemini)",
    version="2.0.0"
)

# CORS configuration
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# ==================== Provider Configuration ====================

# Anthropic (Claude)
ANTHROPIC_API_KEY = os.getenv("ANTHROPIC_API_KEY")

# OpenAI
OPENAI_API_KEY = os.getenv("OPENAI_API_KEY")

# Azure OpenAI
AZURE_OPENAI_API_KEY = os.getenv("AZURE_OPENAI_API_KEY")
AZURE_OPENAI_ENDPOINT = os.getenv("AZURE_OPENAI_ENDPOINT")
AZURE_OPENAI_API_VERSION = os.getenv("AZURE_OPENAI_API_VERSION", "2024-02-01")
AZURE_CHAT_DEPLOYMENT = os.getenv("AZURE_CHAT_DEPLOYMENT", "gpt-4")  # Your chat model deployment name

# Google Gemini
GOOGLE_API_KEY = os.getenv("GOOGLE_API_KEY")
GEMINI_MODEL = os.getenv("GEMINI_MODEL", "gemini-1.5-pro")

# ==================== Initialize Clients ====================

anthropic_client = None
azure_openai_client = None
gemini_model = None

# Initialize Anthropic
if ANTHROPIC_API_KEY:
    try:
        anthropic_client = anthropic.Anthropic(api_key=ANTHROPIC_API_KEY)
        logger.info("✅ Anthropic (Claude) client initialized")
    except Exception as e:
        logger.warning(f"❌ Failed to initialize Anthropic client: {e}")

# Initialize OpenAI
if OPENAI_API_KEY:
    try:
        openai.api_key = OPENAI_API_KEY
        logger.info("✅ OpenAI client initialized")
    except Exception as e:
        logger.warning(f"❌ Failed to initialize OpenAI client: {e}")

# Initialize Azure OpenAI
if AZURE_OPENAI_API_KEY and AZURE_OPENAI_ENDPOINT:
    try:
        azure_openai_client = AzureOpenAI(
            api_key=AZURE_OPENAI_API_KEY,
            api_version=AZURE_OPENAI_API_VERSION,
            azure_endpoint=AZURE_OPENAI_ENDPOINT
        )
        logger.info(f"✅ Azure OpenAI client initialized. Deployment: {AZURE_CHAT_DEPLOYMENT}")
    except Exception as e:
        logger.warning(f"❌ Failed to initialize Azure OpenAI client: {e}")

# Initialize Google Gemini
if GOOGLE_API_KEY:
    try:
        genai.configure(api_key=GOOGLE_API_KEY)
        gemini_model = genai.GenerativeModel(GEMINI_MODEL)
        logger.info(f"✅ Google Gemini initialized. Model: {GEMINI_MODEL}")
    except Exception as e:
        logger.warning(f"❌ Failed to initialize Gemini: {e}")

# ==================== Request/Response Models ====================

class QARequest(BaseModel):
    question: str = Field(..., description="User's question", min_length=1)
    context: str = Field(..., description="Context for answering the question")
    model: Literal["claude", "gpt", "azure", "gemini"] = Field(default="claude", description="Model to use")
    max_tokens: int = Field(default=1000, ge=1, le=4000, description="Maximum tokens in response")
    temperature: float = Field(default=0.7, ge=0, le=1, description="Temperature for generation")

class QAResponse(BaseModel):
    answer: str = Field(..., description="Generated answer")
    model_used: str = Field(..., description="Model that generated the answer")
    tokens_used: int = Field(..., description="Number of tokens used")
    response_time_ms: int = Field(..., description="Response time in milliseconds")

class HealthResponse(BaseModel):
    status: str
    providers: dict

# ==================== API Endpoints ====================

@app.get("/", tags=["Info"])
async def root():
    """Root endpoint"""
    return {
        "service": "Enterprise AI LLM Service",
        "version": "2.0.0",
        "providers": {
            "claude": anthropic_client is not None,
            "openai": OPENAI_API_KEY is not None,
            "azure": azure_openai_client is not None,
            "gemini": gemini_model is not None
        }
    }

@app.get("/health", response_model=HealthResponse, tags=["Health"])
async def health_check():
    """Health check endpoint"""
    return HealthResponse(
        status="healthy",
        providers={
            "claude": {
                "available": anthropic_client is not None,
                "model": "claude-3-5-sonnet-20241022"
            },
            "openai": {
                "available": OPENAI_API_KEY is not None,
                "model": "gpt-4"
            },
            "azure": {
                "available": azure_openai_client is not None,
                "deployment": AZURE_CHAT_DEPLOYMENT
            },
            "gemini": {
                "available": gemini_model is not None,
                "model": GEMINI_MODEL
            }
        }
    )

@app.get("/api/providers", tags=["Info"])
async def list_providers():
    """List available LLM providers"""
    providers = []
    
    if anthropic_client:
        providers.append({
            "id": "claude",
            "name": "Anthropic Claude",
            "model": "claude-3-5-sonnet-20241022",
            "max_tokens": 4096
        })
    
    if OPENAI_API_KEY:
        providers.append({
            "id": "gpt",
            "name": "OpenAI GPT",
            "model": "gpt-4",
            "max_tokens": 4096
        })
    
    if azure_openai_client:
        providers.append({
            "id": "azure",
            "name": "Azure OpenAI",
            "deployment": AZURE_CHAT_DEPLOYMENT,
            "max_tokens": 4096
        })
    
    if gemini_model:
        providers.append({
            "id": "gemini",
            "name": "Google Gemini",
            "model": GEMINI_MODEL,
            "max_tokens": 8192
        })
    
    return {"providers": providers, "default": "claude" if anthropic_client else "gpt"}

@app.post("/api/generate", response_model=QAResponse, tags=["Generation"])
async def generate_answer(request: QARequest):
    """
    Generate answer to a question based on provided context
    
    Supported models:
    - claude: Anthropic Claude 3.5 Sonnet
    - gpt: OpenAI GPT-4
    - azure: Azure OpenAI (your deployment)
    - gemini: Google Gemini 1.5 Pro
    """
    start_time = time.time()

    try:
        logger.info(f"Generating answer using {request.model} model")

        # Construct prompt
        prompt = f"""You are an intelligent enterprise knowledge base assistant. Please answer the question based on the reference documents below.

## Reference Documents
{request.context}

## User Question
{request.question}

## Response Guidelines
1. Prioritize information from the reference documents
2. If the documents don't contain the answer, use your own knowledge and understanding to provide a helpful response
3. Cite specific sources when available (e.g., "According to document section X...")
4. Use professional yet accessible language
5. Structure your answer clearly, use bullet points or numbered lists when appropriate

Please answer:"""

        answer = ""
        tokens_used = 0
        model_used = request.model

        # ==================== Claude ====================
        if request.model == "claude":
            if not anthropic_client:
                raise HTTPException(
                    status_code=status.HTTP_400_BAD_REQUEST,
                    detail="Claude is not available. Set ANTHROPIC_API_KEY"
                )
            try:
                response = anthropic_client.messages.create(
                    model="claude-3-5-sonnet-20241022",
                    max_tokens=request.max_tokens,
                    temperature=request.temperature,
                    messages=[{"role": "user", "content": prompt}]
                )
                answer = response.content[0].text
                tokens_used = response.usage.input_tokens + response.usage.output_tokens
                model_used = "claude-3-5-sonnet"
                logger.info(f"Claude response generated. Tokens: {tokens_used}")
            except Exception as e:
                logger.error(f"Claude API error: {e}")
                raise HTTPException(status_code=500, detail=f"Claude API error: {str(e)}")

        # ==================== OpenAI GPT ====================
        elif request.model == "gpt":
            if not OPENAI_API_KEY:
                raise HTTPException(
                    status_code=status.HTTP_400_BAD_REQUEST,
                    detail="OpenAI is not available. Set OPENAI_API_KEY"
                )
            try:
                response = openai.chat.completions.create(
                    model="gpt-4",
                    messages=[
                        {"role": "system", "content": "You are a helpful assistant that answers questions based on provided context. Be accurate and concise."},
                        {"role": "user", "content": prompt}
                    ],
                    max_tokens=request.max_tokens,
                    temperature=request.temperature
                )
                answer = response.choices[0].message.content
                tokens_used = response.usage.total_tokens
                model_used = "gpt-4"
                logger.info(f"GPT response generated. Tokens: {tokens_used}")
            except Exception as e:
                logger.error(f"OpenAI API error: {e}")
                raise HTTPException(status_code=500, detail=f"OpenAI API error: {str(e)}")

        # ==================== Azure OpenAI ====================
        elif request.model == "azure":
            if not azure_openai_client:
                raise HTTPException(
                    status_code=status.HTTP_400_BAD_REQUEST,
                    detail="Azure OpenAI is not available. Set AZURE_OPENAI_API_KEY and AZURE_OPENAI_ENDPOINT"
                )
            try:
                response = azure_openai_client.chat.completions.create(
                    model=AZURE_CHAT_DEPLOYMENT,
                    messages=[
                        {"role": "system", "content": "You are a helpful assistant that answers questions based on provided context. Be accurate and concise."},
                        {"role": "user", "content": prompt}
                    ],
                    max_tokens=request.max_tokens,
                    temperature=request.temperature
                )
                answer = response.choices[0].message.content
                tokens_used = response.usage.total_tokens
                model_used = f"azure/{AZURE_CHAT_DEPLOYMENT}"
                logger.info(f"Azure OpenAI response generated. Tokens: {tokens_used}")
            except Exception as e:
                logger.error(f"Azure OpenAI API error: {e}")
                raise HTTPException(status_code=500, detail=f"Azure OpenAI error: {str(e)}")

        # ==================== Google Gemini ====================
        elif request.model == "gemini":
            if not gemini_model:
                raise HTTPException(
                    status_code=status.HTTP_400_BAD_REQUEST,
                    detail="Gemini is not available. Set GOOGLE_API_KEY"
                )
            try:
                generation_config = genai.types.GenerationConfig(
                    max_output_tokens=request.max_tokens,
                    temperature=request.temperature
                )
                response = gemini_model.generate_content(
                    prompt,
                    generation_config=generation_config
                )
                answer = response.text
                # Gemini doesn't return exact token count, estimate it
                tokens_used = len(prompt.split()) + len(answer.split())
                model_used = GEMINI_MODEL
                logger.info(f"Gemini response generated. Estimated tokens: {tokens_used}")
            except Exception as e:
                logger.error(f"Gemini API error: {e}")
                raise HTTPException(status_code=500, detail=f"Gemini error: {str(e)}")

        else:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail=f"Unknown model: {request.model}"
            )

        response_time_ms = int((time.time() - start_time) * 1000)

        return QAResponse(
            answer=answer,
            model_used=model_used,
            tokens_used=tokens_used,
            response_time_ms=response_time_ms
        )

    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"Unexpected error: {e}")
        raise HTTPException(status_code=500, detail=f"Failed to generate answer: {str(e)}")

class SummarizeRequest(BaseModel):
    text: str = Field(..., description="Text to summarize", min_length=1)
    max_length: int = Field(default=150, description="Maximum summary length in words")
    model: Literal["claude", "gpt", "azure", "gemini"] = Field(default="claude", description="Model to use")


@app.post("/api/summarize", tags=["Generation"])
async def summarize_text(request: SummarizeRequest):
    """Summarize a given text using specified model"""
    try:
        prompt = f"Please provide a concise summary (max {request.max_length} words) of the following text:\n\n{request.text}"
        summary = ""

        if request.model == "claude" and anthropic_client:
            response = anthropic_client.messages.create(
                model="claude-3-5-sonnet-20241022",
                max_tokens=500,
                messages=[{"role": "user", "content": prompt}]
            )
            summary = response.content[0].text
            
        elif request.model == "gpt" and OPENAI_API_KEY:
            response = openai.chat.completions.create(
                model="gpt-4",
                messages=[{"role": "user", "content": prompt}],
                max_tokens=500
            )
            summary = response.choices[0].message.content
            
        elif request.model == "azure" and azure_openai_client:
            response = azure_openai_client.chat.completions.create(
                model=AZURE_CHAT_DEPLOYMENT,
                messages=[{"role": "user", "content": prompt}],
                max_tokens=500
            )
            summary = response.choices[0].message.content
            
        elif request.model == "gemini" and gemini_model:
            response = gemini_model.generate_content(prompt)
            summary = response.text
            
        else:
            # Fallback to any available provider
            if anthropic_client:
                response = anthropic_client.messages.create(
                    model="claude-3-5-sonnet-20241022",
                    max_tokens=500,
                    messages=[{"role": "user", "content": prompt}]
                )
                summary = response.content[0].text
            elif OPENAI_API_KEY:
                response = openai.chat.completions.create(
                    model="gpt-4",
                    messages=[{"role": "user", "content": prompt}],
                    max_tokens=500
                )
                summary = response.choices[0].message.content
            elif azure_openai_client:
                response = azure_openai_client.chat.completions.create(
                    model=AZURE_CHAT_DEPLOYMENT,
                    messages=[{"role": "user", "content": prompt}],
                    max_tokens=500
                )
                summary = response.choices[0].message.content
            elif gemini_model:
                response = gemini_model.generate_content(prompt)
                summary = response.text
            else:
                raise HTTPException(
                    status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                    detail="No LLM service available"
                )

        return {"summary": summary, "model": request.model}

    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"Error summarizing text: {e}")
        raise HTTPException(status_code=500, detail=str(e))


# ==================== Streaming Endpoints ====================

class StreamRequest(BaseModel):
    question: str = Field(..., description="User's question", min_length=1)
    context: str = Field(default="", description="Context for answering the question")
    model: Literal["claude", "gpt", "azure", "gemini"] = Field(default="claude", description="Model to use")
    max_tokens: int = Field(default=2000, ge=1, le=8000, description="Maximum tokens in response")
    temperature: float = Field(default=0.7, ge=0, le=1, description="Temperature for generation")


async def stream_claude(prompt: str, max_tokens: int, temperature: float) -> AsyncGenerator[str, None]:
    """Stream response from Claude"""
    if not anthropic_client:
        yield f"data: {json.dumps({'error': 'Claude not available'})}\n\n"
        return
    
    try:
        with anthropic_client.messages.stream(
            model="claude-3-5-sonnet-20241022",
            max_tokens=max_tokens,
            temperature=temperature,
            messages=[{"role": "user", "content": prompt}]
        ) as stream:
            for text in stream.text_stream:
                yield f"data: {json.dumps({'content': text, 'done': False})}\n\n"
        yield f"data: {json.dumps({'content': '', 'done': True})}\n\n"
    except Exception as e:
        logger.error(f"Claude streaming error: {e}")
        yield f"data: {json.dumps({'error': str(e)})}\n\n"


async def stream_openai(prompt: str, max_tokens: int, temperature: float) -> AsyncGenerator[str, None]:
    """Stream response from OpenAI"""
    if not OPENAI_API_KEY:
        yield f"data: {json.dumps({'error': 'OpenAI not available'})}\n\n"
        return
    
    try:
        client = openai.OpenAI(api_key=OPENAI_API_KEY)
        stream = client.chat.completions.create(
            model="gpt-4",
            messages=[{"role": "user", "content": prompt}],
            max_tokens=max_tokens,
            temperature=temperature,
            stream=True
        )
        for chunk in stream:
            if chunk.choices[0].delta.content:
                yield f"data: {json.dumps({'content': chunk.choices[0].delta.content, 'done': False})}\n\n"
        yield f"data: {json.dumps({'content': '', 'done': True})}\n\n"
    except Exception as e:
        logger.error(f"OpenAI streaming error: {e}")
        yield f"data: {json.dumps({'error': str(e)})}\n\n"


async def stream_azure(prompt: str, max_tokens: int, temperature: float) -> AsyncGenerator[str, None]:
    """Stream response from Azure OpenAI"""
    if not azure_openai_client:
        yield f"data: {json.dumps({'error': 'Azure OpenAI not available'})}\n\n"
        return
    
    try:
        stream = azure_openai_client.chat.completions.create(
            model=AZURE_CHAT_DEPLOYMENT,
            messages=[{"role": "user", "content": prompt}],
            max_tokens=max_tokens,
            temperature=temperature,
            stream=True
        )
        for chunk in stream:
            if chunk.choices and chunk.choices[0].delta.content:
                yield f"data: {json.dumps({'content': chunk.choices[0].delta.content, 'done': False})}\n\n"
        yield f"data: {json.dumps({'content': '', 'done': True})}\n\n"
    except Exception as e:
        logger.error(f"Azure streaming error: {e}")
        yield f"data: {json.dumps({'error': str(e)})}\n\n"


async def stream_gemini(prompt: str, max_tokens: int, temperature: float) -> AsyncGenerator[str, None]:
    """Stream response from Gemini"""
    if not gemini_model:
        yield f"data: {json.dumps({'error': 'Gemini not available'})}\n\n"
        return
    
    try:
        response = gemini_model.generate_content(
            prompt,
            generation_config=genai.types.GenerationConfig(
                max_output_tokens=max_tokens,
                temperature=temperature
            ),
            stream=True
        )
        for chunk in response:
            if chunk.text:
                yield f"data: {json.dumps({'content': chunk.text, 'done': False})}\n\n"
        yield f"data: {json.dumps({'content': '', 'done': True})}\n\n"
    except Exception as e:
        logger.error(f"Gemini streaming error: {e}")
        yield f"data: {json.dumps({'error': str(e)})}\n\n"


@app.post("/api/generate/stream", tags=["Generation"])
async def generate_stream(request: StreamRequest):
    """
    Generate answer with streaming response (Server-Sent Events)
    
    Returns a stream of JSON objects:
    - {"content": "text chunk", "done": false}
    - {"content": "", "done": true} when complete
    - {"error": "message"} on error
    """
    logger.info(f"Streaming generation using {request.model}")
    
    # Build prompt
    if request.context:
        prompt = f"""Based on the following context, please answer the question accurately.

Context:
{request.context}

Question: {request.question}

Please provide a detailed answer based on the context. If the context doesn't contain enough information, indicate that."""
    else:
        prompt = request.question
    
    # Select streaming generator based on model
    if request.model == "claude":
        generator = stream_claude(prompt, request.max_tokens, request.temperature)
    elif request.model == "gpt":
        generator = stream_openai(prompt, request.max_tokens, request.temperature)
    elif request.model == "azure":
        generator = stream_azure(prompt, request.max_tokens, request.temperature)
    elif request.model == "gemini":
        generator = stream_gemini(prompt, request.max_tokens, request.temperature)
    else:
        async def error_gen():
            yield f"data: {json.dumps({'error': f'Unknown model: {request.model}'})}\n\n"
        generator = error_gen()
    
    return StreamingResponse(
        generator,
        media_type="text/event-stream",
        headers={
            "Cache-Control": "no-cache",
            "Connection": "keep-alive",
            "X-Accel-Buffering": "no"
        }
    )


if __name__ == "__main__":
    port = int(os.getenv("PORT", "8002"))
    host = os.getenv("HOST", "0.0.0.0")

    logger.info(f"Starting LLM Service on {host}:{port}")
    uvicorn.run(
        app,
        host=host,
        port=port,
        log_level="info",
        access_log=True
    )
