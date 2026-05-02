<template>
  <div class="app">
    <header class="app-header">
      <h1>个人物品生命周期管理器</h1>
    </header>
    
    <main class="app-main">
      <div class="statistics-section" v-if="showStatistics">
        <div class="statistics-card">
          <h3>事故最多物品 Top 5</h3>
          <div class="statistics-list">
            <div v-for="(item, index) in mostNegativeEventsItems" :key="'neg-' + item.id" class="statistics-item">
              <span class="rank">{{ index + 1 }}</span>
              <span class="item-name">{{ item.name }}</span>
              <span class="item-count">{{ item.negativeEventCount }} 次负面事件</span>
            </div>
            <div v-if="mostNegativeEventsItems.length === 0" class="empty-statistics">
              暂无数据
            </div>
          </div>
        </div>
        
        <div class="statistics-card">
          <h3>修复次数最多物品 Top 5</h3>
          <div class="statistics-list">
            <div v-for="(item, index) in mostRepairsItems" :key="'rep-' + item.id" class="statistics-item">
              <span class="rank">{{ index + 1 }}</span>
              <span class="item-name">{{ item.name }}</span>
              <span class="item-count">{{ item.repairCount }} 次修复</span>
            </div>
            <div v-if="mostRepairsItems.length === 0" class="empty-statistics">
              暂无数据
            </div>
          </div>
        </div>
      </div>
      
      <div class="toolbar">
        <div class="filter-section">
          <label>分类筛选：</label>
          <select v-model="selectedCategory" @change="filterItems" class="filter-select">
            <option value="">全部</option>
            <option v-for="category in categories" :key="category.value" :value="category.value">
              {{ category.label }}
            </option>
          </select>
        </div>
        
        <div class="filter-section">
          <label>特殊筛选：</label>
          <select v-model="selectedFilter" @change="filterItems" class="filter-select">
            <option value="">全部</option>
            <option value="fast-aging">快速老化物品</option>
            <option value="almost-worn-out">即将报废物品</option>
            <option value="most-negative-events">事故最多物品</option>
            <option value="most-repairs">修复次数最多物品</option>
          </select>
        </div>
        
        <button class="btn btn-primary" @click="openAddModal">
          + 新增物品
        </button>
      </div>
      
      <div class="items-grid">
        <div 
          v-for="item in items" 
          :key="item.id" 
          class="item-card"
          :class="`status-${getItemStatus(item).color}`"
        >
          <div class="card-header">
            <h3 class="item-name">{{ item.name }}</h3>
            <span :class="getStatusClass(item)" :title="getItemStatus(item).description">
              {{ getItemStatus(item).displayName }}
            </span>
          </div>
          
          <div class="card-body">
            <div class="item-info-row">
              <div class="item-info">
                <span class="info-label">分类：</span>
                <span class="info-value">{{ getCategoryLabel(item.category) }}</span>
              </div>
              <div class="item-info">
                <span class="info-label">使用次数：</span>
                <span class="info-value">{{ item.usageCount }}</span>
              </div>
            </div>
            
            <div class="item-info-row">
              <div class="item-info">
                <span class="info-label">修复次数：</span>
                <span class="info-value">{{ item.repairCount || 0 }}</span>
              </div>
              <div class="item-info">
                <span class="info-label">负面事件：</span>
                <span class="info-value highlight-negative">{{ item.negativeEventCount || 0 }}</span>
              </div>
            </div>
            
            <div v-if="item.decayRateMultiplier && item.decayRateMultiplier !== 1" class="item-info decay-info">
              <span class="info-label">衰减速率：</span>
              <span :class="item.decayRateMultiplier > 1 ? 'highlight-negative' : 'highlight-positive'">
                {{ (item.decayRateMultiplier * 100).toFixed(0) }}%
              </span>
            </div>
            
            <div v-if="item.decayPausedUntil" class="item-info decay-info">
              <span class="info-label">衰减暂停至：</span>
              <span class="highlight-positive">{{ formatDate(item.decayPausedUntil) }}</span>
            </div>
            
            <div class="durability-section">
              <div class="durability-header">
                <span class="info-label">耐用度：</span>
                <span class="durability-value">{{ item.durability }}%</span>
                <span v-if="item.recentChange !== 0" class="recent-change" :class="item.recentChange > 0 ? 'positive' : 'negative'">
                  {{ item.recentChange > 0 ? '+' : '' }}{{ item.recentChange }}
                </span>
              </div>
              <div class="durability-bar">
                <div 
                  class="durability-progress" 
                  :style="{ width: item.durability + '%' }"
                  :class="`durability-${getItemStatus(item).color}`"
                ></div>
              </div>
            </div>
            
            <div v-if="item.purchaseDate" class="item-info">
              <span class="info-label">购买日期：</span>
              <span class="info-value">{{ item.purchaseDate }}</span>
            </div>
            <div v-if="item.lastUsedTime" class="item-info">
              <span class="info-label">最后使用：</span>
              <span class="info-value">{{ formatDate(item.lastUsedTime) }}</span>
            </div>
            <div v-if="item.notes" class="item-notes">
              <span class="info-label">备注：</span>
              <span class="info-value">{{ item.notes }}</span>
            </div>
            
            <div v-if="item.recentEvents && item.recentEvents.length > 0" class="events-section">
              <div class="events-header">
                <span class="info-label">最近事件：</span>
              </div>
              <div class="events-list">
                <div 
                  v-for="event in item.recentEvents.slice(0, 3)" 
                  :key="event.id" 
                  class="event-item"
                  :class="getEventClass(event)"
                >
                  <span class="event-type">{{ getEventDisplayName(event.type) }}</span>
                  <span class="event-time">{{ formatDate(event.createdAt) }}</span>
                </div>
              </div>
            </div>
          </div>
          
          <div class="card-actions">
            <div class="action-row">
              <button class="btn btn-success btn-use" @click="useItem(item.id)">
                使用一次
              </button>
              <button class="btn btn-warning" @click="openEditModal(item)">
                编辑
              </button>
              <button class="btn btn-danger" @click="deleteItem(item.id)">
                删除
              </button>
            </div>
            <div class="action-row repair-row">
              <button class="btn btn-repair-normal" @click="normalRepair(item.id)">
                普通修复
              </button>
              <button class="btn btn-repair-strong" @click="strongRepair(item.id)">
                强力修复
              </button>
              <button class="btn btn-maintenance" @click="maintenance(item.id)">
                维护
              </button>
            </div>
          </div>
        </div>
        
        <div v-if="items.length === 0" class="empty-state">
          <p>暂无物品记录</p>
          <p>点击"新增物品"开始管理您的物品</p>
        </div>
      </div>
    </main>
    
    <div v-if="showModal" class="modal-overlay" @click.self="closeModal">
      <div class="modal-content">
        <div class="modal-header">
          <h2>{{ isEdit ? '编辑物品' : '新增物品' }}</h2>
          <button class="modal-close" @click="closeModal">&times;</button>
        </div>
        
        <form @submit.prevent="handleSubmit">
          <div class="form-group">
            <label for="name">物品名称 *</label>
            <input 
              type="text" 
              id="name" 
              v-model="formData.name" 
              required
              placeholder="请输入物品名称"
            >
          </div>
          
          <div class="form-group">
            <label for="category">分类 *</label>
            <select id="category" v-model="formData.category" required>
              <option value="">请选择分类</option>
              <option v-for="category in categories" :key="category.value" :value="category.value">
                {{ category.label }}
              </option>
            </select>
          </div>
          
          <div class="form-group">
            <label for="purchaseDate">购买日期</label>
            <input 
              type="date" 
              id="purchaseDate" 
              v-model="formData.purchaseDate"
            >
          </div>
          
          <div class="form-group">
            <label for="notes">备注</label>
            <textarea 
              id="notes" 
              v-model="formData.notes"
              placeholder="请输入备注信息"
            ></textarea>
          </div>
          
          <div class="modal-footer">
            <button type="button" class="btn btn-default" @click="closeModal">取消</button>
            <button type="submit" class="btn btn-primary">
              {{ isEdit ? '保存修改' : '新增' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { itemApi } from './api'

const items = ref([])
const categories = ref([])
const statuses = ref([])
const eventTypes = ref([])
const mostNegativeEventsItems = ref([])
const mostRepairsItems = ref([])
const selectedCategory = ref('')
const selectedFilter = ref('')
const showModal = ref(false)
const isEdit = ref(false)
const editingItemId = ref(null)
const showStatistics = ref(true)

const formData = ref({
  name: '',
  category: '',
  purchaseDate: '',
  notes: ''
})

const categoryMap = {
  'ELECTRONICS': '电子产品',
  'CLOTHING': '衣物',
  'FURNITURE': '家具',
  'BOOKS': '书籍',
  'OTHER': '其他'
}

const statusMap = {
  'STABLE_GOOD': { displayName: '稳定良好', color: 'stable-good', description: '高耐久 + 无异常' },
  'NORMAL_USE': { displayName: '正常使用', color: 'normal-use', description: '轻微衰减' },
  'DAMAGED_FLUCTUATING': { displayName: '受损波动', color: 'damaged-fluctuating', description: '存在负面事件' },
  'UNSTABLE': { displayName: '不稳定状态', color: 'unstable', description: '频繁损坏' },
  'ALMOST_WORN_OUT': { displayName: '接近报废', color: 'almost-worn-out', description: '不可逆损伤' }
}

const getCategoryLabel = (category) => {
  return categoryMap[category] || category
}

const getItemStatus = (item) => {
  if (!item || item.status) {
    return statusMap[item?.status] || statusMap['NORMAL_USE']
  }
  
  const durability = item.durability || 100
  const negativeEventCount = item.negativeEventCount || 0
  
  if (durability < 20) {
    return statusMap['ALMOST_WORN_OUT']
  }
  if (negativeEventCount >= 5) {
    return statusMap['UNSTABLE']
  }
  if (negativeEventCount >= 2) {
    return statusMap['DAMAGED_FLUCTUATING']
  }
  if (durability >= 80 && negativeEventCount === 0) {
    return statusMap['STABLE_GOOD']
  }
  return statusMap['NORMAL_USE']
}

const getStatusClass = (item) => {
  return `status-${getItemStatus(item).color}`
}

const getEventDisplayName = (type) => {
  const eventTypeMap = {
    'SLIGHT_DAMAGE': '轻微损坏',
    'SEVERE_DAMAGE': '严重损坏',
    'STATUS_POLLUTION': '状态污染',
    'SHORT_TERM_STABLE': '短期稳定',
    'USE': '使用物品',
    'NORMAL_REPAIR': '普通修复',
    'STRONG_REPAIR': '强力修复',
    'MAINTENANCE': '维护',
    'REPAIR_FAILED': '修复失败'
  }
  return eventTypeMap[type] || type
}

const getEventClass = (event) => {
  const negativeTypes = ['SLIGHT_DAMAGE', 'SEVERE_DAMAGE', 'STATUS_POLLUTION', 'REPAIR_FAILED']
  const positiveTypes = ['SHORT_TERM_STABLE', 'NORMAL_REPAIR', 'STRONG_REPAIR', 'MAINTENANCE']
  
  if (negativeTypes.includes(event.type)) {
    return 'event-negative'
  }
  if (positiveTypes.includes(event.type)) {
    return 'event-positive'
  }
  return 'event-neutral'
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const loadItems = async (category = null, filter = null) => {
  try {
    const response = await itemApi.getAllItems(category, filter)
    items.value = response.data
  } catch (error) {
    console.error('加载物品列表失败:', error)
    alert('加载物品列表失败')
  }
}

const loadCategories = async () => {
  try {
    const response = await itemApi.getCategories()
    categories.value = response.data
  } catch (error) {
    console.error('加载分类列表失败:', error)
    categories.value = [
      { value: 'ELECTRONICS', label: '电子产品' },
      { value: 'CLOTHING', label: '衣物' },
      { value: 'FURNITURE', label: '家具' },
      { value: 'BOOKS', label: '书籍' },
      { value: 'OTHER', label: '其他' }
    ]
  }
}

const loadStatuses = async () => {
  try {
    const response = await itemApi.getStatuses()
    statuses.value = response.data
  } catch (error) {
    console.error('加载状态列表失败:', error)
  }
}

const loadEventTypes = async () => {
  try {
    const response = await itemApi.getEventTypes()
    eventTypes.value = response.data
  } catch (error) {
    console.error('加载事件类型失败:', error)
  }
}

const loadStatistics = async () => {
  try {
    const [negResponse, repResponse] = await Promise.all([
      itemApi.getMostNegativeEventsItems(5),
      itemApi.getMostRepairsItems(5)
    ])
    mostNegativeEventsItems.value = negResponse.data
    mostRepairsItems.value = repResponse.data
  } catch (error) {
    console.error('加载统计数据失败:', error)
  }
}

const filterItems = () => {
  const category = selectedCategory.value || null
  const filter = selectedFilter.value || null
  loadItems(category, filter)
  loadStatistics()
}

const openAddModal = () => {
  isEdit.value = false
  editingItemId.value = null
  formData.value = {
    name: '',
    category: '',
    purchaseDate: '',
    notes: ''
  }
  showModal.value = true
}

const openEditModal = (item) => {
  isEdit.value = true
  editingItemId.value = item.id
  formData.value = {
    name: item.name,
    category: item.category,
    purchaseDate: item.purchaseDate || '',
    notes: item.notes || ''
  }
  showModal.value = true
}

const closeModal = () => {
  showModal.value = false
}

const handleSubmit = async () => {
  try {
    if (isEdit.value) {
      await itemApi.updateItem(editingItemId.value, formData.value)
      alert('更新成功')
    } else {
      await itemApi.createItem(formData.value)
      alert('新增成功')
    }
    closeModal()
    filterItems()
  } catch (error) {
    console.error('操作失败:', error)
    alert('操作失败')
  }
}

const useItem = async (itemId) => {
  try {
    await itemApi.useItem(itemId)
    filterItems()
  } catch (error) {
    console.error('使用物品失败:', error)
    alert('使用物品失败')
  }
}

const normalRepair = async (itemId) => {
  try {
    const response = await itemApi.normalRepair(itemId)
    alert('普通修复成功！耐用度 +' + response.data.recentChange)
    filterItems()
  } catch (error) {
    console.error('普通修复失败:', error)
    alert('普通修复失败')
  }
}

const strongRepair = async (itemId) => {
  try {
    const response = await itemApi.strongRepair(itemId)
    const lastEvent = response.data.recentEvents?.[0]
    if (lastEvent && lastEvent.type === 'REPAIR_FAILED') {
      alert('强力修复失败！')
    } else {
      alert('强力修复成功！耐用度 +' + response.data.recentChange)
    }
    filterItems()
  } catch (error) {
    console.error('强力修复失败:', error)
    alert('强力修复失败')
  }
}

const maintenance = async (itemId) => {
  try {
    await itemApi.maintenance(itemId)
    alert('维护完成！衰减速度已降低')
    filterItems()
  } catch (error) {
    console.error('维护失败:', error)
    alert('维护失败')
  }
}

const deleteItem = async (itemId) => {
  if (confirm('确定要删除这个物品吗？')) {
    try {
      await itemApi.deleteItem(itemId)
      filterItems()
    } catch (error) {
      console.error('删除物品失败:', error)
      alert('删除物品失败')
    }
  }
}

onMounted(() => {
  loadCategories()
  loadStatuses()
  loadEventTypes()
  loadItems()
  loadStatistics()
})
</script>

<style scoped>
.app {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.app-header {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  padding: 20px 40px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

.app-header h1 {
  font-size: 24px;
  font-weight: 600;
}

.app-main {
  flex: 1;
  padding: 20px;
}

.statistics-section {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 20px;
  margin-bottom: 24px;
}

.statistics-card {
  background: white;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

.statistics-card h3 {
  margin: 0 0 16px 0;
  font-size: 16px;
  color: #303133;
  border-bottom: 2px solid #667eea;
  padding-bottom: 8px;
}

.statistics-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.statistics-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 12px;
  background: #f5f7fa;
  border-radius: 4px;
}

.statistics-item .rank {
  width: 24px;
  height: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #667eea;
  color: white;
  border-radius: 50%;
  font-size: 12px;
  font-weight: 600;
}

.statistics-item .item-name {
  flex: 1;
  font-weight: 500;
  color: #303133;
}

.statistics-item .item-count {
  color: #909399;
  font-size: 13px;
}

.empty-statistics {
  text-align: center;
  color: #909399;
  padding: 20px;
}

.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  flex-wrap: wrap;
  gap: 16px;
}

.filter-section {
  display: flex;
  align-items: center;
  gap: 8px;
}

.filter-section label {
  font-weight: 500;
  color: #606266;
}

.filter-select {
  padding: 8px 16px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  font-size: 14px;
  background: white;
  cursor: pointer;
  min-width: 150px;
}

.filter-select:focus {
  outline: none;
  border-color: #409eff;
}

.items-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(350px, 1fr));
  gap: 20px;
}

.item-card {
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  padding: 20px;
  transition: all 0.3s ease;
  border-left: 4px solid;
}

.item-card.status-stable-good {
  border-left-color: #67c23a;
}

.item-card.status-normal-use {
  border-left-color: #e6a23c;
}

.item-card.status-damaged-fluctuating {
  border-left-color: #ff9800;
}

.item-card.status-unstable {
  border-left-color: #ff5722;
}

.item-card.status-almost-worn-out {
  border-left-color: #f56c6c;
}

.item-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.15);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 16px;
}

.item-name {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  margin: 0;
  flex: 1;
  margin-right: 12px;
}

.card-body {
  margin-bottom: 16px;
}

.item-info-row {
  display: flex;
  gap: 16px;
  margin-bottom: 8px;
}

.item-info {
  display: flex;
  font-size: 14px;
  flex: 1;
}

.decay-info {
  background: #f5f7fa;
  padding: 8px 12px;
  border-radius: 4px;
  margin-bottom: 8px;
}

.highlight-negative {
  color: #f56c6c;
  font-weight: 600;
}

.highlight-positive {
  color: #67c23a;
  font-weight: 600;
}

.durability-section {
  margin: 12px 0;
  padding: 12px;
  background: #f5f7fa;
  border-radius: 4px;
}

.durability-header {
  display: flex;
  align-items: center;
  margin-bottom: 8px;
  gap: 8px;
}

.durability-value {
  font-weight: 600;
  color: #303133;
}

.recent-change {
  font-weight: 600;
  font-size: 12px;
  padding: 2px 6px;
  border-radius: 4px;
}

.recent-change.positive {
  color: #67c23a;
  background: rgba(103, 194, 58, 0.1);
}

.recent-change.negative {
  color: #f56c6c;
  background: rgba(245, 108, 108, 0.1);
}

.durability-bar {
  width: 100%;
  height: 8px;
  background: #e4e7ed;
  border-radius: 4px;
  overflow: hidden;
}

.durability-progress {
  height: 100%;
  transition: width 0.3s ease;
  border-radius: 4px;
}

.durability-stable-good {
  background: linear-gradient(90deg, #67c23a, #95d475);
}

.durability-normal-use {
  background: linear-gradient(90deg, #e6a23c, #ebb563);
}

.durability-damaged-fluctuating {
  background: linear-gradient(90deg, #ff9800, #ffb74d);
}

.durability-unstable {
  background: linear-gradient(90deg, #ff5722, #ff7043);
}

.durability-almost-worn-out {
  background: linear-gradient(90deg, #f56c6c, #f78989);
}

.item-notes {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid #ebeef5;
  font-size: 14px;
}

.info-label {
  color: #909399;
  min-width: 80px;
}

.info-value {
  color: #303133;
  flex: 1;
  word-break: break-word;
}

.events-section {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid #ebeef5;
}

.events-header {
  margin-bottom: 8px;
}

.events-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.event-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 6px 10px;
  border-radius: 4px;
  font-size: 13px;
}

.event-negative {
  background: rgba(245, 108, 108, 0.1);
  border-left: 3px solid #f56c6c;
}

.event-positive {
  background: rgba(103, 194, 58, 0.1);
  border-left: 3px solid #67c23a;
}

.event-neutral {
  background: #f5f7fa;
  border-left: 3px solid #909399;
}

.event-type {
  font-weight: 500;
}

.event-negative .event-type {
  color: #f56c6c;
}

.event-positive .event-type {
  color: #67c23a;
}

.event-neutral .event-type {
  color: #606266;
}

.event-time {
  color: #909399;
  font-size: 12px;
}

.card-actions {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.action-row {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.repair-row {
  padding-top: 12px;
  border-top: 1px solid #ebeef5;
}

.btn-use {
  margin-right: auto;
}

.empty-state {
  grid-column: 1 / -1;
  text-align: center;
  padding: 60px 20px;
  color: #909399;
}

.empty-state p:first-child {
  font-size: 18px;
  margin-bottom: 8px;
}

.status-stable-good {
  background: rgba(103, 194, 58, 0.1);
  color: #67c23a;
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.status-normal-use {
  background: rgba(230, 162, 60, 0.1);
  color: #e6a23c;
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.status-damaged-fluctuating {
  background: rgba(255, 152, 0, 0.1);
  color: #ff9800;
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.status-unstable {
  background: rgba(255, 87, 34, 0.1);
  color: #ff5722;
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.status-almost-worn-out {
  background: rgba(245, 108, 108, 0.1);
  color: #f56c6c;
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal-content {
  background: white;
  border-radius: 8px;
  width: 90%;
  max-width: 500px;
  max-height: 90vh;
  overflow-y: auto;
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px;
  border-bottom: 1px solid #ebeef5;
}

.modal-header h2 {
  margin: 0;
  font-size: 18px;
  color: #303133;
}

.modal-close {
  background: none;
  border: none;
  font-size: 24px;
  color: #909399;
  cursor: pointer;
  padding: 0;
  line-height: 1;
}

.modal-close:hover {
  color: #f56c6c;
}

.form-group {
  margin-bottom: 16px;
}

.form-group label {
  display: block;
  margin-bottom: 8px;
  font-weight: 500;
  color: #303133;
}

.form-group input,
.form-group select,
.form-group textarea {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  font-size: 14px;
  box-sizing: border-box;
}

.form-group input:focus,
.form-group select:focus,
.form-group textarea:focus {
  outline: none;
  border-color: #409eff;
}

.form-group textarea {
  min-height: 80px;
  resize: vertical;
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 20px;
  border-top: 1px solid #ebeef5;
}

.btn {
  padding: 8px 16px;
  border: none;
  border-radius: 4px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.btn-primary {
  background: #409eff;
  color: white;
}

.btn-primary:hover {
  background: #66b1ff;
}

.btn-success {
  background: #67c23a;
  color: white;
}

.btn-success:hover {
  background: #85ce61;
}

.btn-warning {
  background: #e6a23c;
  color: white;
}

.btn-warning:hover {
  background: #ebb563;
}

.btn-danger {
  background: #f56c6c;
  color: white;
}

.btn-danger:hover {
  background: #f78989;
}

.btn-default {
  background: #ffffff;
  color: #606266;
  border: 1px solid #dcdfe6;
}

.btn-default:hover {
  background: #f5f7fa;
  border-color: #c0c4cc;
}

.btn-repair-normal {
  background: #909399;
  color: white;
}

.btn-repair-normal:hover {
  background: #a6a9ad;
}

.btn-repair-strong {
  background: #409eff;
  color: white;
}

.btn-repair-strong:hover {
  background: #66b1ff;
}

.btn-maintenance {
  background: #67c23a;
  color: white;
}

.btn-maintenance:hover {
  background: #85ce61;
}

@media (max-width: 768px) {
  .app-header {
    padding: 16px 20px;
  }
  
  .app-header h1 {
    font-size: 20px;
  }
  
  .toolbar {
    flex-direction: column;
    align-items: stretch;
  }
  
  .filter-section {
    justify-content: space-between;
  }
  
  .filter-select {
    flex: 1;
  }
  
  .items-grid {
    grid-template-columns: 1fr;
  }
  
  .action-row {
    flex-direction: column;
  }
  
  .btn-use {
    margin-right: 0;
  }
  
  .statistics-section {
    grid-template-columns: 1fr;
  }
}
</style>
