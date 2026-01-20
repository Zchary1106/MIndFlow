from fastapi import FastAPI, HTTPException, status
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field
from sentence_transformers import SentenceTransformer
from typing import List, Optional, Literal
from openai import AzureOpenAI
import numpy as np
import uvicorn
import logging
import os

# Configure logging
logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

app = FastAPI(
    title="Enterprise AI Embedding Service",
    description="Document and text embedding service using multiple providers (Local, Azure OpenAI)",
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

# Local Model (SentenceTransformer)
LOCAL_MODEL_NAME = os.getenv("MODEL_NAME", "all-MiniLM-L6-v2")
local_model = None

# Azure OpenAI Configuration
AZURE_OPENAI_API_KEY = os.getenv("AZURE_OPENAI_API_KEY")
AZURE_OPENAI_ENDPOINT = os.getenv("AZURE_OPENAI_ENDPOINT")  # e.g., https://your-resource.openai.azure.com/
AZURE_OPENAI_API_VERSION = os.getenv("AZURE_OPENAI_API_VERSION", "2024-02-01")
AZURE_EMBEDDING_DEPLOYMENT = os.getenv("AZURE_EMBEDDING_DEPLOYMENT", "text-embedding-ada-002")  # Your deployment name

azure_client = None

# ==================== Initialize Providers ====================

# Initialize local model
logger.info(f"Loading local embedding model: {LOCAL_MODEL_NAME}")
try:
    local_model = SentenceTransformer(LOCAL_MODEL_NAME)
    logger.info(f"Local model loaded successfully. Embedding dimension: {local_model.get_sentence_embedding_dimension()}")
except Exception as e:
    logger.warning(f"Failed to load local model: {e}")

# Initialize Azure OpenAI client
if AZURE_OPENAI_API_KEY and AZURE_OPENAI_ENDPOINT:
    try:
        azure_client = AzureOpenAI(
            api_key=AZURE_OPENAI_API_KEY,
            api_version=AZURE_OPENAI_API_VERSION,
            azure_endpoint=AZURE_OPENAI_ENDPOINT
        )
        logger.info(f"Azure OpenAI client initialized. Deployment: {AZURE_EMBEDDING_DEPLOYMENT}")
    except Exception as e:
        logger.warning(f"Failed to initialize Azure OpenAI client: {e}")

# ==================== Request/Response Models ====================

class EmbeddingRequest(BaseModel):
    text: str = Field(..., description="Text to embed", min_length=1)
    provider: Literal["local", "azure"] = Field(default="local", description="Embedding provider to use")
    normalize: bool = Field(default=True, description="Normalize embedding vector")

class BatchEmbeddingRequest(BaseModel):
    texts: List[str] = Field(..., description="List of texts to embed", min_items=1)
    provider: Literal["local", "azure"] = Field(default="local", description="Embedding provider to use")
    normalize: bool = Field(default=True, description="Normalize embedding vectors")

class EmbeddingResponse(BaseModel):
    embedding: List[float] = Field(..., description="Embedding vector")
    dimension: int = Field(..., description="Vector dimension")
    model: str = Field(..., description="Model name used")
    provider: str = Field(..., description="Provider used")

class BatchEmbeddingResponse(BaseModel):
    embeddings: List[List[float]] = Field(..., description="List of embedding vectors")
    dimension: int = Field(..., description="Vector dimension")
    count: int = Field(..., description="Number of embeddings")
    model: str = Field(..., description="Model name used")
    provider: str = Field(..., description="Provider used")

class HealthResponse(BaseModel):
    status: str
    providers: dict

# ==================== Helper Functions ====================

def normalize_embedding(embedding: List[float]) -> List[float]:
    """Normalize embedding vector to unit length"""
    arr = np.array(embedding)
    norm = np.linalg.norm(arr)
    if norm > 0:
        arr = arr / norm
    return arr.tolist()

async def get_local_embedding(text: str, normalize: bool = True) -> tuple[List[float], int, str]:
    """Get embedding using local SentenceTransformer model"""
    if local_model is None:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Local embedding model not available"
        )
    
    embedding = local_model.encode(
        text,
        normalize_embeddings=normalize,
        show_progress_bar=False
    )
    return embedding.tolist(), len(embedding), LOCAL_MODEL_NAME

async def get_azure_embedding(text: str, normalize: bool = True) -> tuple[List[float], int, str]:
    """Get embedding using Azure OpenAI"""
    if azure_client is None:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Azure OpenAI not configured. Set AZURE_OPENAI_API_KEY and AZURE_OPENAI_ENDPOINT"
        )
    
    try:
        response = azure_client.embeddings.create(
            input=text,
            model=AZURE_EMBEDDING_DEPLOYMENT
        )
        embedding = response.data[0].embedding
        
        if normalize:
            embedding = normalize_embedding(embedding)
        
        return embedding, len(embedding), f"azure/{AZURE_EMBEDDING_DEPLOYMENT}"
    except Exception as e:
        logger.error(f"Azure OpenAI embedding error: {e}")
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail=f"Azure OpenAI error: {str(e)}"
        )

async def get_local_batch_embeddings(texts: List[str], normalize: bool = True) -> tuple[List[List[float]], int, str]:
    """Get batch embeddings using local model"""
    if local_model is None:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Local embedding model not available"
        )
    
    embeddings = local_model.encode(
        texts,
        normalize_embeddings=normalize,
        show_progress_bar=False,
        batch_size=32
    )
    return [emb.tolist() for emb in embeddings], len(embeddings[0]), LOCAL_MODEL_NAME

async def get_azure_batch_embeddings(texts: List[str], normalize: bool = True) -> tuple[List[List[float]], int, str]:
    """Get batch embeddings using Azure OpenAI"""
    if azure_client is None:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Azure OpenAI not configured"
        )
    
    try:
        response = azure_client.embeddings.create(
            input=texts,
            model=AZURE_EMBEDDING_DEPLOYMENT
        )
        embeddings = [item.embedding for item in response.data]
        
        if normalize:
            embeddings = [normalize_embedding(emb) for emb in embeddings]
        
        return embeddings, len(embeddings[0]), f"azure/{AZURE_EMBEDDING_DEPLOYMENT}"
    except Exception as e:
        logger.error(f"Azure OpenAI batch embedding error: {e}")
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail=f"Azure OpenAI error: {str(e)}"
        )

# ==================== API Endpoints ====================

@app.get("/", tags=["Info"])
async def root():
    """Root endpoint"""
    return {
        "service": "Enterprise AI Embedding Service",
        "version": "2.0.0",
        "providers": {
            "local": {
                "available": local_model is not None,
                "model": LOCAL_MODEL_NAME if local_model else None
            },
            "azure": {
                "available": azure_client is not None,
                "deployment": AZURE_EMBEDDING_DEPLOYMENT if azure_client else None
            }
        },
        "status": "running"
    }

@app.get("/health", response_model=HealthResponse, tags=["Health"])
async def health_check():
    """Health check endpoint"""
    return HealthResponse(
        status="healthy",
        providers={
            "local": {
                "available": local_model is not None,
                "model": LOCAL_MODEL_NAME,
                "dimension": local_model.get_sentence_embedding_dimension() if local_model else None
            },
            "azure": {
                "available": azure_client is not None,
                "deployment": AZURE_EMBEDDING_DEPLOYMENT,
                "dimension": 1536  # Azure text-embedding-ada-002 dimension
            }
        }
    )

@app.post("/api/embed", response_model=EmbeddingResponse, tags=["Embedding"])
async def create_embedding(request: EmbeddingRequest):
    """
    Create embedding for a single text
    
    Providers:
    - local: Use local SentenceTransformer model (default, free)
    - azure: Use Azure OpenAI Embedding API
    """
    try:
        logger.info(f"Creating embedding using {request.provider} provider, text length: {len(request.text)}")
        
        if request.provider == "azure":
            embedding, dimension, model = await get_azure_embedding(request.text, request.normalize)
        else:
            embedding, dimension, model = await get_local_embedding(request.text, request.normalize)
        
        return EmbeddingResponse(
            embedding=embedding,
            dimension=dimension,
            model=model,
            provider=request.provider
        )
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"Error creating embedding: {e}")
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail=f"Failed to create embedding: {str(e)}"
        )

@app.post("/api/embed/batch", response_model=BatchEmbeddingResponse, tags=["Embedding"])
async def create_batch_embeddings(request: BatchEmbeddingRequest):
    """
    Create embeddings for multiple texts
    
    Providers:
    - local: Use local SentenceTransformer model (default, free)
    - azure: Use Azure OpenAI Embedding API
    """
    try:
        logger.info(f"Creating batch embeddings using {request.provider} provider for {len(request.texts)} texts")
        
        if request.provider == "azure":
            embeddings, dimension, model = await get_azure_batch_embeddings(request.texts, request.normalize)
        else:
            embeddings, dimension, model = await get_local_batch_embeddings(request.texts, request.normalize)
        
        return BatchEmbeddingResponse(
            embeddings=embeddings,
            dimension=dimension,
            count=len(embeddings),
            model=model,
            provider=request.provider
        )
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"Error creating batch embeddings: {e}")
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail=f"Failed to create batch embeddings: {str(e)}"
        )

@app.get("/api/model/info", tags=["Info"])
async def model_info():
    """Get model information for all providers"""
    info = {
        "providers": {}
    }
    
    if local_model:
        info["providers"]["local"] = {
            "model_name": LOCAL_MODEL_NAME,
            "dimension": local_model.get_sentence_embedding_dimension(),
            "max_sequence_length": local_model.max_seq_length,
            "tokenizer": str(type(local_model.tokenizer).__name__)
        }
    
    if azure_client:
        info["providers"]["azure"] = {
            "deployment": AZURE_EMBEDDING_DEPLOYMENT,
            "dimension": 1536,  # text-embedding-ada-002
            "max_tokens": 8191,
            "endpoint": AZURE_OPENAI_ENDPOINT
        }
    
    return info

@app.get("/api/providers", tags=["Info"])
async def list_providers():
    """List available embedding providers"""
    providers = []
    
    if local_model:
        providers.append({
            "id": "local",
            "name": "Local SentenceTransformer",
            "model": LOCAL_MODEL_NAME,
            "dimension": local_model.get_sentence_embedding_dimension(),
            "cost": "free"
        })
    
    if azure_client:
        providers.append({
            "id": "azure",
            "name": "Azure OpenAI",
            "model": AZURE_EMBEDDING_DEPLOYMENT,
            "dimension": 1536,
            "cost": "paid"
        })
    
    return {"providers": providers, "default": "local"}

if __name__ == "__main__":
    port = int(os.getenv("PORT", "8001"))
    host = os.getenv("HOST", "0.0.0.0")

    logger.info(f"Starting Embedding Service on {host}:{port}")
    uvicorn.run(
        app,
        host=host,
        port=port,
        log_level="info",
        access_log=True
    )
