import request from '../utils/request'

// 登录
export function login(data) {
  return request.post('/auth/login', data)
}

// ---------- 菜品 ----------
export function getDishPage(params) {
  return request.get('/dish/page', { params })
}

export function getDishStats() {
  return request.get('/dish/stats')
}

export function getDish(id) {
  return request.get(`/dish/${id}`)
}

export function createDish(data) {
  return request.post('/dish', data)
}

export function updateDish(data) {
  return request.put('/dish', data)
}

export function deleteDish(id) {
  return request.delete(`/dish/${id}`)
}

export function listDishByCategory(category) {
  return request.get(`/dish/list/${category}`)
}

// 下载导入模板
export function downloadTemplate() {
  return request.get('/dish/template', { responseType: 'blob' })
}

// 导入
export function importDish(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/dish/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 导出单个菜品
export function exportDish(id) {
  return request.get(`/dish/export/${id}`, { responseType: 'blob' })
}

// ---------- 规则 ----------
export function getRuleList() {
  return request.get('/rule/list')
}

export function saveRule(data) {
  return request.post('/rule/save', data)
}

export function getDict() {
  return request.get('/rule/dict')
}

// ---------- 周食谱 ----------
export function getWeekMenu(weekStartDate) {
  return request.get('/week-menu/list', { params: { weekStartDate } })
}

export function generateWeekMenu(weekStartDate) {
  return request.post('/week-menu/generate', { weekStartDate })
}

export function editWeekCell(data) {
  return request.post('/week-menu/edit-cell', data)
}

export function publishWeekMenu(weekStartDate) {
  return request.post('/week-menu/publish', null, { params: { weekStartDate } })
}

export function unpublishWeekMenu(weekStartDate) {
  return request.post('/week-menu/unpublish', null, { params: { weekStartDate } })
}

export function exportWeekMenu(weekStartDate) {
  return request.get('/week-menu/export', { params: { weekStartDate }, responseType: 'blob' })
}

// ---------- 季度管理 ----------
export function getQuarterList() {
  return request.get('/quarter/list')
}

export function getQuarter(id) {
  return request.get(`/quarter/${id}`)
}

export function createQuarter(data) {
  return request.post('/quarter', data)
}

export function updateQuarter(data) {
  return request.put('/quarter', data)
}

export function deleteQuarter(id) {
  return request.delete(`/quarter/${id}`)
}

export function generateQuarter(id) {
  return request.post(`/quarter/${id}/generate`)
}

export function publishQuarter(id) {
  return request.post(`/quarter/${id}/publish`)
}

export function unpublishQuarter(id) {
  return request.post(`/quarter/${id}/unpublish`)
}

export function exportQuarter(id) {
  return request.get(`/quarter/${id}/export`, { responseType: 'blob' })
}
