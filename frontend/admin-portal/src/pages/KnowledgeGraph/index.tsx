import { useEffect, useRef, useState } from 'react'
import { Card, Space, Button, Select, Slider, Typography, Tag, Tooltip, Spin } from 'antd'
import {
  ZoomInOutlined,
  ZoomOutOutlined,
  ReloadOutlined,
  NodeIndexOutlined,
  ApartmentOutlined,
} from '@ant-design/icons'
import * as d3 from 'd3'

const { Text, Title } = Typography

// 节点类型
interface GraphNode extends d3.SimulationNodeDatum {
  id: string
  name: string
  type: 'document' | 'concept' | 'entity' | 'question'
  size: number
  color: string
  description?: string
}

// 边类型
interface GraphLink extends d3.SimulationLinkDatum<GraphNode> {
  source: string | GraphNode
  target: string | GraphNode
  type: 'contains' | 'relates' | 'answers' | 'similar'
  strength: number
}

// 图谱数据
interface GraphData {
  nodes: GraphNode[]
  links: GraphLink[]
}

// 模拟知识图谱数据
const generateMockGraphData = (): GraphData => {
  const documents = [
    { id: 'doc-1', name: '产品技术文档', type: 'document' as const },
    { id: 'doc-2', name: '企业规章制度', type: 'document' as const },
    { id: 'doc-3', name: '销售培训资料', type: 'document' as const },
    { id: 'doc-4', name: 'API 接口文档', type: 'document' as const },
    { id: 'doc-5', name: '用户操作手册', type: 'document' as const },
  ]

  const concepts = [
    { id: 'concept-1', name: '微服务架构', type: 'concept' as const },
    { id: 'concept-2', name: 'RAG 技术', type: 'concept' as const },
    { id: 'concept-3', name: '向量检索', type: 'concept' as const },
    { id: 'concept-4', name: '权限管理', type: 'concept' as const },
    { id: 'concept-5', name: '任务调度', type: 'concept' as const },
    { id: 'concept-6', name: 'AI 问答', type: 'concept' as const },
  ]

  const entities = [
    { id: 'entity-1', name: 'Spring Boot', type: 'entity' as const },
    { id: 'entity-2', name: 'Milvus', type: 'entity' as const },
    { id: 'entity-3', name: 'Claude API', type: 'entity' as const },
    { id: 'entity-4', name: 'React', type: 'entity' as const },
    { id: 'entity-5', name: 'MySQL', type: 'entity' as const },
  ]

  const questions = [
    { id: 'qa-1', name: '如何部署系统？', type: 'question' as const },
    { id: 'qa-2', name: '权限如何配置？', type: 'question' as const },
    { id: 'qa-3', name: '文档如何上传？', type: 'question' as const },
  ]

  const typeColors: Record<string, string> = {
    document: '#1677ff',
    concept: '#52c41a',
    entity: '#722ed1',
    question: '#fa8c16',
  }

  const typeSizes: Record<string, number> = {
    document: 30,
    concept: 25,
    entity: 20,
    question: 22,
  }

  const nodes: GraphNode[] = [...documents, ...concepts, ...entities, ...questions].map((item) => ({
    ...item,
    size: typeSizes[item.type],
    color: typeColors[item.type],
    description: `${item.type === 'document' ? '文档' : item.type === 'concept' ? '概念' : item.type === 'entity' ? '实体' : '问题'}: ${item.name}`,
  }))

  const links: GraphLink[] = [
    // 文档包含概念
    { source: 'doc-1', target: 'concept-1', type: 'contains', strength: 0.9 },
    { source: 'doc-1', target: 'concept-2', type: 'contains', strength: 0.85 },
    { source: 'doc-4', target: 'concept-1', type: 'contains', strength: 0.8 },
    { source: 'doc-2', target: 'concept-4', type: 'contains', strength: 0.95 },
    { source: 'doc-3', target: 'concept-6', type: 'contains', strength: 0.7 },
    { source: 'doc-5', target: 'concept-5', type: 'contains', strength: 0.75 },
    
    // 概念关联实体
    { source: 'concept-1', target: 'entity-1', type: 'relates', strength: 0.9 },
    { source: 'concept-2', target: 'entity-2', type: 'relates', strength: 0.95 },
    { source: 'concept-2', target: 'entity-3', type: 'relates', strength: 0.88 },
    { source: 'concept-3', target: 'entity-2', type: 'relates', strength: 0.92 },
    { source: 'concept-1', target: 'entity-5', type: 'relates', strength: 0.7 },
    
    // 问题由文档回答
    { source: 'qa-1', target: 'doc-1', type: 'answers', strength: 0.85 },
    { source: 'qa-1', target: 'doc-5', type: 'answers', strength: 0.6 },
    { source: 'qa-2', target: 'doc-2', type: 'answers', strength: 0.9 },
    { source: 'qa-3', target: 'doc-5', type: 'answers', strength: 0.95 },
    
    // 概念之间的相似关系
    { source: 'concept-2', target: 'concept-3', type: 'similar', strength: 0.8 },
    { source: 'concept-2', target: 'concept-6', type: 'similar', strength: 0.75 },
    { source: 'concept-4', target: 'concept-5', type: 'similar', strength: 0.5 },
    
    // 实体关联
    { source: 'entity-1', target: 'entity-5', type: 'relates', strength: 0.7 },
    { source: 'entity-4', target: 'entity-1', type: 'relates', strength: 0.6 },
  ]

  return { nodes, links }
}

// 边类型颜色
const linkColors: Record<string, string> = {
  contains: '#1677ff',
  relates: '#52c41a',
  answers: '#fa8c16',
  similar: '#d9d9d9',
}

const KnowledgeGraph = () => {
  const svgRef = useRef<SVGSVGElement>(null)
  const containerRef = useRef<HTMLDivElement>(null)
  const [loading, setLoading] = useState(true)
  const [graphData, setGraphData] = useState<GraphData | null>(null)
  const [selectedNode, setSelectedNode] = useState<GraphNode | null>(null)
  const [zoom, setZoom] = useState(1)
  const [filterType, setFilterType] = useState<string>('all')
  const [linkStrength, setLinkStrength] = useState(0.5)

  // 加载数据
  useEffect(() => {
    setLoading(true)
    // 模拟API请求
    setTimeout(() => {
      setGraphData(generateMockGraphData())
      setLoading(false)
    }, 1000)
  }, [])

  // 渲染图谱
  useEffect(() => {
    if (!graphData || !svgRef.current || !containerRef.current) return

    const svg = d3.select(svgRef.current)
    const container = containerRef.current
    const width = container.clientWidth
    const height = container.clientHeight || 600

    // 清空现有内容
    svg.selectAll('*').remove()

    // 过滤数据
    let filteredNodes = graphData.nodes
    let filteredLinks = graphData.links

    if (filterType !== 'all') {
      filteredNodes = graphData.nodes.filter((n) => n.type === filterType)
      const nodeIds = new Set(filteredNodes.map((n) => n.id))
      filteredLinks = graphData.links.filter(
        (l) => {
          const sourceId = typeof l.source === 'string' ? l.source : l.source.id
          const targetId = typeof l.target === 'string' ? l.target : l.target.id
          return nodeIds.has(sourceId) && nodeIds.has(targetId)
        }
      )
    }

    filteredLinks = filteredLinks.filter((l) => l.strength >= linkStrength)

    // 设置 SVG 尺寸
    svg.attr('width', width).attr('height', height)

    // 创建容器组（用于缩放和平移）
    const g = svg.append('g')

    // 缩放行为
    const zoomBehavior = d3.zoom<SVGSVGElement, unknown>()
      .scaleExtent([0.1, 4])
      .on('zoom', (event) => {
        g.attr('transform', event.transform)
        setZoom(event.transform.k)
      })

    svg.call(zoomBehavior)

    // 创建力导向模拟
    const simulation = d3.forceSimulation<GraphNode>(filteredNodes)
      .force('link', d3.forceLink<GraphNode, GraphLink>(filteredLinks)
        .id((d) => d.id)
        .distance(100)
        .strength((d) => d.strength * 0.5))
      .force('charge', d3.forceManyBody().strength(-300))
      .force('center', d3.forceCenter(width / 2, height / 2))
      .force('collision', d3.forceCollide().radius((d: any) => d.size + 10))

    // 绘制连线
    const link = g.append('g')
      .selectAll('line')
      .data(filteredLinks)
      .join('line')
      .attr('stroke', (d) => linkColors[d.type])
      .attr('stroke-opacity', 0.6)
      .attr('stroke-width', (d) => Math.sqrt(d.strength) * 2)

    // 绘制节点
    const node = g.append('g')
      .selectAll('g')
      .data(filteredNodes)
      .join('g')
      .attr('cursor', 'pointer')
      .call(d3.drag<SVGGElement, GraphNode>()
        .on('start', (event, d) => {
          if (!event.active) simulation.alphaTarget(0.3).restart()
          d.fx = d.x
          d.fy = d.y
        })
        .on('drag', (event, d) => {
          d.fx = event.x
          d.fy = event.y
        })
        .on('end', (event, d) => {
          if (!event.active) simulation.alphaTarget(0)
          d.fx = null
          d.fy = null
        }) as any)

    // 节点圆形
    node.append('circle')
      .attr('r', (d) => d.size)
      .attr('fill', (d) => d.color)
      .attr('stroke', '#fff')
      .attr('stroke-width', 2)
      .on('click', (_event, d) => {
        setSelectedNode(d)
      })
      .on('mouseover', function() {
        d3.select(this).attr('stroke-width', 4)
      })
      .on('mouseout', function() {
        d3.select(this).attr('stroke-width', 2)
      })

    // 节点标签
    node.append('text')
      .text((d) => d.name)
      .attr('x', 0)
      .attr('y', (d) => d.size + 15)
      .attr('text-anchor', 'middle')
      .attr('font-size', 12)
      .attr('fill', '#333')
      .attr('pointer-events', 'none')

    // 节点图标（类型标识）
    node.append('text')
      .text((d) => {
        switch (d.type) {
          case 'document': return '📄'
          case 'concept': return '💡'
          case 'entity': return '🔧'
          case 'question': return '❓'
          default: return ''
        }
      })
      .attr('x', 0)
      .attr('y', 5)
      .attr('text-anchor', 'middle')
      .attr('font-size', (d) => d.size * 0.8)
      .attr('pointer-events', 'none')

    // 更新位置
    simulation.on('tick', () => {
      link
        .attr('x1', (d: any) => d.source.x)
        .attr('y1', (d: any) => d.source.y)
        .attr('x2', (d: any) => d.target.x)
        .attr('y2', (d: any) => d.target.y)

      node.attr('transform', (d: any) => `translate(${d.x},${d.y})`)
    })

    // 初始缩放
    svg.call(zoomBehavior.transform, d3.zoomIdentity.translate(0, 0).scale(zoom))

    return () => {
      simulation.stop()
    }
  }, [graphData, filterType, linkStrength, zoom])

  const handleZoomIn = () => setZoom((z) => Math.min(z * 1.2, 4))
  const handleZoomOut = () => setZoom((z) => Math.max(z / 1.2, 0.1))
  const handleReset = () => {
    setZoom(1)
    setFilterType('all')
    setLinkStrength(0.5)
    setSelectedNode(null)
  }

  return (
    <div className="fade-in" style={{ height: 'calc(100vh - 200px)' }}>
      <Card
        title={
          <Space>
            <ApartmentOutlined />
            <span>知识图谱</span>
            {graphData && (
              <Tag color="blue">{graphData.nodes.length} 节点 · {graphData.links.length} 关系</Tag>
            )}
          </Space>
        }
        extra={
          <Space>
            <Select
              value={filterType}
              onChange={setFilterType}
              style={{ width: 120 }}
              options={[
                { label: '全部类型', value: 'all' },
                { label: '📄 文档', value: 'document' },
                { label: '💡 概念', value: 'concept' },
                { label: '🔧 实体', value: 'entity' },
                { label: '❓ 问题', value: 'question' },
              ]}
            />
            <Tooltip title="关系强度过滤">
              <div style={{ width: 120, display: 'flex', alignItems: 'center', gap: 8 }}>
                <NodeIndexOutlined />
                <Slider
                  min={0}
                  max={1}
                  step={0.1}
                  value={linkStrength}
                  onChange={setLinkStrength}
                  style={{ flex: 1, margin: 0 }}
                />
              </div>
            </Tooltip>
            <Button icon={<ZoomInOutlined />} onClick={handleZoomIn} />
            <Button icon={<ZoomOutOutlined />} onClick={handleZoomOut} />
            <Button icon={<ReloadOutlined />} onClick={handleReset}>重置</Button>
          </Space>
        }
        style={{ height: '100%', display: 'flex', flexDirection: 'column' }}
        bodyStyle={{ flex: 1, padding: 0, position: 'relative', overflow: 'hidden' }}
      >
        {loading ? (
          <div style={{ 
            display: 'flex', 
            justifyContent: 'center', 
            alignItems: 'center', 
            height: '100%' 
          }}>
            <Spin size="large" tip="加载知识图谱..." />
          </div>
        ) : (
          <>
            <div 
              ref={containerRef} 
              style={{ width: '100%', height: '100%', backgroundColor: '#fafafa' }}
            >
              <svg ref={svgRef} style={{ width: '100%', height: '100%' }} />
            </div>

            {/* 图例 */}
            <div style={{
              position: 'absolute',
              bottom: 16,
              left: 16,
              backgroundColor: 'rgba(255,255,255,0.95)',
              padding: 12,
              borderRadius: 8,
              boxShadow: '0 2px 8px rgba(0,0,0,0.1)',
            }}>
              <Text strong style={{ display: 'block', marginBottom: 8 }}>图例</Text>
              <Space direction="vertical" size={4}>
                <Space><Tag color="#1677ff">📄 文档</Tag></Space>
                <Space><Tag color="#52c41a">💡 概念</Tag></Space>
                <Space><Tag color="#722ed1">🔧 实体</Tag></Space>
                <Space><Tag color="#fa8c16">❓ 问题</Tag></Space>
              </Space>
              <div style={{ marginTop: 8, borderTop: '1px solid #f0f0f0', paddingTop: 8 }}>
                <Text type="secondary" style={{ fontSize: 11 }}>线条颜色表示关系类型</Text>
                <div style={{ marginTop: 4 }}>
                  <Space size={4}>
                    <span style={{ width: 20, height: 3, backgroundColor: '#1677ff', display: 'inline-block' }} />
                    <Text style={{ fontSize: 11 }}>包含</Text>
                  </Space>
                  <Space size={4} style={{ marginLeft: 8 }}>
                    <span style={{ width: 20, height: 3, backgroundColor: '#52c41a', display: 'inline-block' }} />
                    <Text style={{ fontSize: 11 }}>关联</Text>
                  </Space>
                </div>
              </div>
            </div>

            {/* 选中节点信息 */}
            {selectedNode && (
              <div style={{
                position: 'absolute',
                top: 16,
                right: 16,
                backgroundColor: 'rgba(255,255,255,0.95)',
                padding: 16,
                borderRadius: 8,
                boxShadow: '0 2px 8px rgba(0,0,0,0.15)',
                maxWidth: 280,
              }}>
                <Space direction="vertical" style={{ width: '100%' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <Title level={5} style={{ margin: 0 }}>{selectedNode.name}</Title>
                    <Button 
                      type="text" 
                      size="small" 
                      onClick={() => setSelectedNode(null)}
                    >
                      ✕
                    </Button>
                  </div>
                  <Tag color={selectedNode.color}>
                    {selectedNode.type === 'document' ? '📄 文档' :
                     selectedNode.type === 'concept' ? '💡 概念' :
                     selectedNode.type === 'entity' ? '🔧 实体' : '❓ 问题'}
                  </Tag>
                  <Text type="secondary">{selectedNode.description}</Text>
                  <div style={{ marginTop: 8 }}>
                    <Button type="primary" size="small" block>
                      查看详情
                    </Button>
                  </div>
                </Space>
              </div>
            )}

            {/* 缩放比例 */}
            <div style={{
              position: 'absolute',
              bottom: 16,
              right: 16,
              backgroundColor: 'rgba(255,255,255,0.9)',
              padding: '4px 8px',
              borderRadius: 4,
            }}>
              <Text type="secondary" style={{ fontSize: 12 }}>
                缩放: {(zoom * 100).toFixed(0)}%
              </Text>
            </div>
          </>
        )}
      </Card>
    </div>
  )
}

export default KnowledgeGraph
