<template>
  <div class="app">
    <header class="app-header">
      <h1>个人物品生命周期管理器</h1>
    </header>
    
    <main class="app-main">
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
            <span :class="getStatusClass(item)">{{ getItemStatus(item).displayName }}</span>
          </div>
          
          <div class="card-body">
            <div class="item-info">
              <span class="info-label">分类：</span>
              <span class="info-value">{{ getCategoryLabel(item.category) }}</span>
            </div>
            <div class="item-info">
              <span class="info-label">使用次数：</span>
              <span class="info-value">{{ item.usageCount }}</span>
            </div>
            
            <div class="durability-section">
              <div class="durability-header">
                <span class="info-label">耐用度：</span>
                <span class="durability-value">{{ item.durability }}%</span>
                <span v-if="item.recentChange !== 0" class="recent-change">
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
          </div>
          
          <div class="card-actions">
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
import { ref, onMounted } from 'vue'
import { itemApi } from './api'

const items = ref([])
const categories = ref([])
const selectedCategory = ref('')
const selectedFilter = ref('')
const showModal = ref(false)
const isEdit = ref(false)
const editingItemId = ref(null)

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

const getCategoryLabel = (category) => {
  return categoryMap[category] || category
}

const getItemStatus = (item) => {
  const durability = item.durability || 100
  if (durability >= 80) {
    return { displayName: '良好', color: 'good' }
  } else if (durability >= 50) {
    return { displayName: '普通', color: 'normal' }
  } else if (durability >= 20) {
    return { displayName: '破损', color: 'damaged' }
  } else {
    return { displayName: '报废', color: 'worn-out' }
  }
}

const getStatusClass = (item) => {
  return `status-${getItemStatus(item).color}`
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

const filterItems = () => {
  const category = selectedCategory.value || null
  const filter = selectedFilter.value || null
  loadItems(category, filter)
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
  loadItems()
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
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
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

.item-card.status-good {
  border-left-color: #67c23a;
}

.item-card.status-normal {
  border-left-color: #e6a23c;
}

.item-card.status-damaged {
  border-left-color: #ff9800;
}

.item-card.status-worn-out {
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

.item-info {
  display: flex;
  margin-bottom: 8px;
  font-size: 14px;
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
  color: #f56c6c;
  font-size: 12px;
  padding: 2px 6px;
  background: rgba(245, 108, 108, 0.1);
  border-radius: 4px;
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

.durability-good {
  background: linear-gradient(90deg, #67c23a, #95d475);
}

.durability-normal {
  background: linear-gradient(90deg, #e6a23c, #ebb563);
}

.durability-damaged {
  background: linear-gradient(90deg, #ff9800, #ffb74d);
}

.durability-worn-out {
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

.card-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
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

.status-good {
  background: rgba(103, 194, 58, 0.1);
  color: #67c23a;
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.status-normal {
  background: rgba(230, 162, 60, 0.1);
  color: #e6a23c;
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.status-damaged {
  background: rgba(255, 152, 0, 0.1);
  color: #ff9800;
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.status-worn-out {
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
  
  .card-actions {
    flex-direction: column;
  }
  
  .btn-use {
    margin-right: 0;
  }
}
</style>
