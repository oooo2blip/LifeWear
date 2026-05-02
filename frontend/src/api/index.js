import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json'
  }
})

export const itemApi = {
  getAllItems: (category = null) => {
    const params = category ? { category } : {}
    return api.get('/items', { params })
  },
  
  getItemById: (id) => {
    return api.get(`/items/${id}`)
  },
  
  createItem: (item) => {
    return api.post('/items', item)
  },
  
  updateItem: (id, item) => {
    return api.put(`/items/${id}`, item)
  },
  
  deleteItem: (id) => {
    return api.delete(`/items/${id}`)
  },
  
  useItem: (id) => {
    return api.post(`/items/${id}/use`)
  },
  
  getCategories: () => {
    return api.get('/items/categories')
  }
}

export default api
