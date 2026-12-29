<template>
  <div>
    <el-card>
      <!-- 搜索栏 -->
      <div class="toolbar">
        <el-input v-model="query.name" placeholder="按名称搜索" clearable style="width: 200px" @keyup.enter="loadData" />
        <el-select v-model="query.category" placeholder="按类别筛选" clearable style="width: 140px">
          <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
        </el-select>
        <el-button type="primary" @click="loadData">查询</el-button>
        <el-button type="success" @click="openCreate">新建菜品</el-button>
        <el-button @click="downloadTemplate">下载导入模板</el-button>
        <el-upload :show-file-list="false" :before-upload="handleImport" accept=".xlsx" style="display: inline-block">
          <el-button type="warning">导入 Excel</el-button>
        </el-upload>
      </div>

      <!-- 表格 -->
      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="名称" min-width="120" />
        <el-table-column prop="category" label="类别" width="90">
          <template #default="{ row }">
            <el-tag :type="categoryTagType(row.category)">{{ row.category }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="price" label="价格(元)" width="100" />
        <el-table-column label="配方" min-width="220">
          <template #default="{ row }">
            <div v-for="m in row.materials" :key="m.id" class="material-line">
              {{ m.materialName }} {{ m.quantity }}{{ m.unit }} × ¥{{ m.unitPrice }} = ¥{{ m.amount }}
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="warning" @click="exportOne(row)">导出</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        class="pagination"
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @current-change="loadData"
        @size-change="loadData"
      />
    </el-card>

    <!-- 新建/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑菜品' : '新建菜品'" width="760px" destroy-on-close>
      <el-form :model="form" :rules="formRules" ref="formRef" label-width="80px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="菜品名称" />
        </el-form-item>
        <el-form-item label="类别" prop="category">
          <el-select v-model="form.category" placeholder="选择类别">
            <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" placeholder="备注" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>

        <el-divider content-position="left">配方明细（价格自动计算）</el-divider>

        <div v-for="(m, index) in form.materials" :key="index" class="material-row">
          <el-form-item label-width="0" :prop="`materials.${index}.materialName`" :rules="[{ required: true, message: '必填', trigger: 'blur' }]">
            <el-input v-model="m.materialName" placeholder="材料名称" />
          </el-form-item>
          <el-input-number v-model="m.quantity" :min="0" :precision="3" :step="0.1" controls-position="right" placeholder="用量" />
          <el-select v-model="m.unit" placeholder="单位" style="width: 90px">
            <el-option v-for="u in units" :key="u" :label="u" :value="u" />
          </el-select>
          <el-input-number v-model="m.unitPrice" :min="0" :precision="2" :step="0.5" controls-position="right" placeholder="单价(元)" />
          <span class="amount">= ¥{{ calcAmount(m) }}</span>
          <el-button type="danger" circle plain size="small" @click="removeMaterial(index)">✕</el-button>
        </div>

        <el-button class="add-btn" type="primary" plain @click="addMaterial">＋ 添加材料</el-button>

        <el-divider />
        <div class="total-price">
          菜品总价：<span class="price">¥{{ totalPrice }}</span>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getDishPage, createDish, updateDish, deleteDish,
  downloadTemplate as downloadTemplateApi, importDish, exportDish
} from '../api'

const categories = ['荤', '半荤', '素', '汤']
const units = ['kg', 'g', '个', '份', '毫升', '片', '块']

const list = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ pageNum: 1, pageSize: 10, name: '', category: '' })

const dialogVisible = ref(false)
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
    } catch (e) {}
  })
}

const handleDelete = (row) => {
  ElMessageBox.confirm(`确定删除菜品「${row.name}」吗？`, '提示', { type: 'warning' })
    .then(async () => {
      try {
        await deleteDish(row.id)
        ElMessage.success('删除成功')
        loadData()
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
})
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 16px;
  flex-wrap: wrap;
  align-items: center;
}
.material-line {
  font-size: 12px;
  color: #666;
}
.pagination {
  margin-top: 16px;
  justify-content: flex-end;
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
.amount {
  width: 110px;
  text-align: right;
  color: #e6a23c;
  font-size: 13px;
  white-space: nowrap;
}
.add-btn {
  width: 100%;
  border-style: dashed;
}
.total-price {
  text-align: right;
  font-size: 16px;
}
.price {
  color: #f56c6c;
  font-size: 22px;
  font-weight: bold;
}
</style>
