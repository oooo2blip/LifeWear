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
  const usageCount = item.usageCount || 0
  if (usageCount <= 10) {
    return { displayName: '新品', color: 'new' }
  } else if (usageCount <= 30) {
    return { displayName: '使用中', color: 'in-use' }
  } else {
    return { displayName: '高损耗', color: 'high-wear' }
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

const loadItems = async (category = null) => {
  try {
    const response = await itemApi.getAllItems(category)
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
  if (selectedCategory.value) {
    loadItems(selectedCategory.value)
  } else {
    loadItems()
  }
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

.item-card.status-new {
  border-left-color: #67c23a;
}

.item-card.status-in-use {
  border-left-color: #e6a23c;
}

.item-card.status-high-wear {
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
