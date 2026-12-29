<template>
  <div class="page-container">
    <!-- 统计卡片 -->
    <div class="stat-cards">
      <div class="stat-card">
        <div class="stat-icon" style="background: #fdf0e0; color: #e6a23c">
          <el-icon><ForkSpoon /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-num">{{ stats.total }}</div>
          <div class="stat-label">菜品总数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: #e7f8ee; color: #67c23a">
          <el-icon><Select /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-num">{{ stats.enabled }}</div>
          <div class="stat-label">启用中</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: #f4f4f5; color: #909399">
          <el-icon><CircleClose /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-num">{{ stats.disabled }}</div>
          <div class="stat-label">已停用</div>
        </div>
      </div>
    </div>

    <el-card>
      <!-- 工具栏 -->
      <div class="toolbar">
        <div class="toolbar-left">
          <el-input v-model="query.name" placeholder="按名称搜索" clearable style="width: 220px" @keyup.enter="handleSearch" @clear="handleSearch">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-select v-model="query.category" placeholder="按类别筛选" clearable style="width: 140px" @change="handleSearch">
            <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
          </el-select>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>查询
          </el-button>
        </div>
        <div class="toolbar-right">
          <el-button @click="downloadTemplate">
            <el-icon><Download /></el-icon>下载模板
          </el-button>
          <el-upload :show-file-list="false" :before-upload="handleImport" accept=".xlsx" style="display: inline-block; margin-right: 8px">
            <el-button>
              <el-icon><Upload /></el-icon>导入 Excel
            </el-button>
          </el-upload>
          <el-button type="primary" @click="openCreate">
            <el-icon><Plus /></el-icon>新建菜品
          </el-button>
        </div>
      </div>

      <!-- 表格 -->
      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="70" align="center" />
        <el-table-column prop="name" label="菜品名称" min-width="130">
          <template #default="{ row }">
            <span class="dish-name">{{ row.name }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="category" label="类别" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="categoryTagType(row.category)" effect="light" round>{{ row.category }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="价格" width="110" align="right">
          <template #default="{ row }">
            <span class="price-text">¥{{ row.price }}</span>
          </template>
        </el-table-column>
        <el-table-column label="配方明细" min-width="240">
          <template #default="{ row }">
            <div class="material-list">
              <div v-for="m in row.materials" :key="m.id" class="material-line">
                <span class="material-name">{{ m.materialName }}</span>
                <span class="material-calc">{{ m.quantity }}{{ m.unit }} × ¥{{ m.unitPrice }}</span>
                <span class="material-amount">¥{{ m.amount }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="110" show-overflow-tooltip />
        <el-table-column label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain" size="small">
              {{ row.status === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">
              <el-icon><Edit /></el-icon>编辑
            </el-button>
            <el-button link type="warning" @click="exportOne(row)">
              <el-icon><Download /></el-icon>导出
            </el-button>
            <el-button link type="danger" @click="handleDelete(row)">
              <el-icon><Delete /></el-icon>删除
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无菜品，点击「新建菜品」开始添加" :image-size="80" />
        </template>
      </el-table>

      <el-pagination
        class="pagination"
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @current-change="loadData"
        @size-change="loadData"
      />
    </el-card>

    <!-- 新建/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑菜品' : '新建菜品'" width="780px" destroy-on-close :close-on-click-modal="false">
      <el-form :model="form" :rules="formRules" ref="formRef" label-width="80px">
        <div class="dialog-form-row">
          <el-form-item label="名称" prop="name" class="flex-item">
            <el-input v-model="form.name" placeholder="请输入菜品名称" />
          </el-form-item>
          <el-form-item label="类别" prop="category" class="flex-item">
            <el-select v-model="form.category" placeholder="选择类别" style="width: 100%">
              <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
            </el-select>
          </el-form-item>
        </div>
        <div class="dialog-form-row">
          <el-form-item label="备注" class="flex-item">
            <el-input v-model="form.remark" placeholder="备注（选填）" />
          </el-form-item>
          <el-form-item label="状态" class="flex-item">
            <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
          </el-form-item>
        </div>

        <el-divider content-position="left">
          <span class="divider-title">配方明细（价格自动计算）</span>
        </el-divider>

        <!-- 配方表头 -->
        <div class="material-head">
          <span style="flex: 2">材料名称</span>
          <span style="flex: 1">用量</span>
          <span style="width: 90px">单位</span>
          <span style="flex: 1">单价(元)</span>
          <span style="width: 110px; text-align: right">小计</span>
          <span style="width: 40px"></span>
        </div>

        <div v-for="(m, index) in form.materials" :key="index" class="material-row">
          <el-form-item label-width="0" class="material-name-field" :prop="`materials.${index}.materialName`" :rules="[{ required: true, message: '必填', trigger: 'blur' }]">
            <el-input v-model="m.materialName" placeholder="材料名称" />
          </el-form-item>
          <el-input-number v-model="m.quantity" :min="0.001" :precision="3" :step="0.1" controls-position="right" placeholder="用量" class="num-field" />
          <el-select v-model="m.unit" placeholder="单位" class="unit-field">
            <el-option v-for="u in units" :key="u" :label="u" :value="u" />
          </el-select>
          <el-input-number v-model="m.unitPrice" :min="0" :precision="2" :step="0.5" controls-position="right" placeholder="单价" class="num-field" />
          <span class="amount">¥{{ calcAmount(m) }}</span>
          <el-button type="danger" circle plain size="small" @click="removeMaterial(index)">
            <el-icon><Close /></el-icon>
          </el-button>
        </div>

        <el-button class="add-btn" type="primary" plain @click="addMaterial">
          <el-icon><Plus /></el-icon>添加材料
        </el-button>

        <div class="total-price">
          菜品总价：<span class="price">¥{{ totalPrice }}</span>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getDishPage, getDishStats, createDish, updateDish, deleteDish,
  downloadTemplate as downloadTemplateApi, importDish, exportDish
} from '../api'

const categories = ['荤', '半荤', '素', '汤']
const units = ['kg', 'g', '个', '份', '毫升', '片', '块']

const list = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ pageNum: 1, pageSize: 10, name: '', category: '' })

// 统计卡片（来自后端全量统计，不受分页/筛选影响）
const stats = reactive({ total: 0, enabled: 0, disabled: 0 })

const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref(null)
const formRef = ref()
const form = reactive({
  name: '',
  category: '',
  remark: '',
  status: 1,
  materials: []
})

const formRules = {
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  category: [{ required: true, message: '请选择类别', trigger: 'change' }]
}

const categoryTagType = (c) => {
  const map = { '荤': 'danger', '半荤': 'warning', '素': 'success', '汤': 'info' }
  return map[c] || 'info'
}

const calcAmount = (m) => {
  const q = Number(m.quantity) || 0
  const p = Number(m.unitPrice) || 0
  return (q * p).toFixed(2)
}

const totalPrice = computed(() => {
  return form.materials.reduce((sum, m) => sum + Number(calcAmount(m)), 0).toFixed(2)
})

const loadData = async () => {
  loading.value = true
  try {
    const res = await getDishPage(query)
    list.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

const loadStats = async () => {
  try {
    const res = await getDishStats()
    Object.assign(stats, res.data || { total: 0, enabled: 0, disabled: 0 })
  } catch (e) {}
}

const handleSearch = () => {
  query.pageNum = 1
  loadData()
}

const addMaterial = () => {
  form.materials.push({ materialName: '', quantity: 1, unit: 'g', unitPrice: 0 })
}

const removeMaterial = (index) => {
  form.materials.splice(index, 1)
}

const openCreate = () => {
  editingId.value = null
  Object.assign(form, { name: '', category: '', remark: '', status: 1, materials: [] })
  addMaterial()
  dialogVisible.value = true
}

const openEdit = (row) => {
  editingId.value = row.id
  form.name = row.name
  form.category = row.category
  form.remark = row.remark
  form.status = row.status
  form.materials = row.materials.map((m) => ({
    id: m.id,
    materialName: m.materialName,
    quantity: Number(m.quantity),
    unit: m.unit,
    unitPrice: Number(m.unitPrice)
  }))
  dialogVisible.value = true
}

const handleSave = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    if (form.materials.length === 0) {
      ElMessage.warning('请至少添加一条配方明细')
      return
    }
    const payload = {
      id: editingId.value,
      name: form.name,
      category: form.category,
      remark: form.remark,
      status: form.status,
      materials: form.materials.map((m) => ({
        id: m.id,
        materialName: m.materialName,
        quantity: m.quantity,
        unit: m.unit,
        unitPrice: m.unitPrice
      }))
    }
    saving.value = true
    try {
      if (editingId.value) {
        await updateDish(payload)
        ElMessage.success('修改成功')
      } else {
        await createDish(payload)
        ElMessage.success('新增成功')
      }
      dialogVisible.value = false
      loadData()
      loadStats()
    } catch (e) {
    } finally {
      saving.value = false
    }
  })
}

const handleDelete = (row) => {
  ElMessageBox.confirm(`确定删除菜品「${row.name}」吗？`, '删除确认', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
    .then(async () => {
      try {
        await deleteDish(row.id)
        ElMessage.success('删除成功')
        loadData()
        loadStats()
      } catch (e) {}
    })
    .catch(() => {})
}

const downloadTemplate = async () => {
  const res = await downloadTemplateApi()
  const blob = new Blob([res.data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = '菜品导入模板.xlsx'
  a.click()
  URL.revokeObjectURL(url)
}

const handleImport = async (file) => {
  try {
    const res = await importDish(file)
    ElMessage.success(`导入完成：成功 ${res.data.successCount} 条，失败 ${res.data.failCount} 条`)
    if (res.data.failMessages && res.data.failMessages.length > 0) {
      ElMessageBox.alert(res.data.failMessages.join('\n'), '导入失败明细', { type: 'warning', customStyle: { whiteSpace: 'pre-wrap' } })
    }
    loadData()
    loadStats()
  } catch (e) {}
  return false
}

const exportOne = async (row) => {
  const res = await exportDish(row.id)
  const blob = new Blob([res.data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `${row.name}_配方.xlsx`
  a.click()
  URL.revokeObjectURL(url)
}

onMounted(() => {
  loadData()
  loadStats()
})
</script>

<style scoped>
/* 统计卡片 */
.stat-cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  margin-bottom: 16px;
}
.stat-card {
  background: #fff;
  border-radius: 10px;
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}
.stat-icon {
  width: 52px;
  height: 52px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26px;
}
.stat-num {
  font-size: 26px;
  font-weight: 700;
  color: #303133;
  line-height: 1.2;
}
.stat-label {
  font-size: 13px;
  color: #909399;
}

.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  flex-wrap: wrap;
  gap: 10px;
}
.toolbar-left,
.toolbar-right {
  display: flex;
  gap: 10px;
  align-items: center;
  flex-wrap: wrap;
}

.dish-name {
  font-weight: 600;
  color: #303133;
}
.price-text {
  color: #f56c6c;
  font-weight: 600;
}

.material-list {
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.material-line {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
}
.material-name {
  color: #606266;
  flex: 1;
}
.material-calc {
  color: #909399;
}
.material-amount {
  color: #e6a23c;
  min-width: 52px;
  text-align: right;
}

.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}

/* 弹窗内配方表单 */
.dialog-form-row {
  display: flex;
  gap: 16px;
}
.flex-item {
  flex: 1;
}
.divider-title {
  font-weight: 600;
  color: #303133;
}
.material-head {
  display: flex;
  gap: 8px;
  align-items: center;
  padding: 8px 4px;
  color: #909399;
  font-size: 12px;
  background: #fafafa;
  border-radius: 4px;
  margin-bottom: 4px;
}
.material-row {
  display: flex;
  gap: 8px;
  margin-bottom: 8px;
  align-items: center;
}
.material-row .el-form-item {
  margin-bottom: 0;
}
.material-name-field {
  flex: 2;
}
.num-field {
  flex: 1;
  min-width: 90px;
}
.unit-field {
  width: 90px;
}
.amount {
  width: 110px;
  text-align: right;
  color: #e6a23c;
  font-size: 13px;
  white-space: nowrap;
  font-weight: 600;
}
.add-btn {
  width: 100%;
  border-style: dashed;
  margin-top: 4px;
}
.total-price {
  text-align: right;
  font-size: 15px;
  margin-top: 12px;
  color: #606266;
}
.price {
  color: #f56c6c;
  font-size: 24px;
  font-weight: 700;
}
</style>
