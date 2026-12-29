<template>
  <div>
    <el-card>
      <div class="toolbar">
        <div class="left">
          <el-date-picker v-model="weekStartDate" type="date" placeholder="选择周一" value-format="YYYY-MM-DD" @change="loadData" />
          <el-button type="primary" @click="handleGenerate">重新生成本周</el-button>
          <el-button type="success" @click="handlePublish">确认发布</el-button>
          <el-button @click="handleExport">导出 Excel</el-button>
        </div>
        <el-tag :type="status === 'published' ? 'success' : 'info'">
          {{ status === 'published' ? '已发布' : '草稿' }}
        </el-tag>
      </div>

      <!-- 周食谱表格：行 = 星期 × 餐次，列 = 类别 -->
      <el-table :data="tableRows" border v-loading="loading" :span-method="spanMethod">
        <el-table-column prop="dayLabel" label="星期" width="90" />
        <el-table-column prop="mealLabel" label="餐次" width="70" />
        <el-table-column v-for="c in categories" :key="c" :label="c" min-width="160">
          <template #default="{ row }">
            <div v-for="cell in row.cells[c]" :key="cell.id" class="cell">
              <div class="cell-name">{{ cell.dishName || '—' }}</div>
              <div class="cell-actions">
                <el-button link type="primary" size="small" @click="openReplace(cell, c)">替换</el-button>
                <el-button link type="danger" size="small" @click="handleRemoveCell(cell)">删除</el-button>
              </div>
            </div>
            <el-button v-if="!row.cells[c].length" link type="primary" size="small" @click="openAdd(row, c)">＋新增</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 选择菜品弹窗 -->
    <el-dialog v-model="replaceVisible" title="选择菜品" width="500px">
      <el-select v-model="selectedDish" filterable placeholder="选择菜品" style="width: 100%">
        <el-option v-for="d in candidateDishes" :key="d.id" :label="`${d.name} (¥${d.price})`" :value="d.id" />
      </el-select>
      <template #footer>
        <el-button @click="replaceVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmReplace">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getWeekMenu, generateWeekMenu, editWeekCell,
  publishWeekMenu, exportWeekMenu, listDishByCategory
} from '../api'

const categories = ['荤', '半荤', '素', '汤']
const meals = ['早', '中', '晚']
const dayLabels = ['', '周一', '周二', '周三', '周四', '周五', '周六', '周日']

const weekStartDate = ref('')
const menus = ref([])
const loading = ref(false)
const status = ref('draft')

// 构建表格行：7 天 × 3 餐 = 21 行
const tableRows = computed(() => {
  const rows = []
  for (let day = 1; day <= 7; day++) {
    for (const meal of meals) {
      const cells = {}
      categories.forEach((c) => (cells[c] = []))
      rows.push({ day, meal, dayLabel: dayLabels[day], mealLabel: meal, cells })
    }
  }
  menus.value.forEach((m) => {
    const row = rows.find((r) => r.day === m.dayOfWeek && r.meal === m.mealType)
    if (row && row.cells[m.category]) {
      row.cells[m.category].push(m)
    }
  })
  return rows
})

// 合并星期列和餐次列
const spanMethod = ({ rowIndex, columnIndex }) => {
  if (columnIndex === 0) {
    // 星期列：每 3 行合并
    if (rowIndex % 3 === 0) return { rowspan: 3, colspan: 1 }
    return { rowspan: 0, colspan: 0 }
  }
  return {}
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getWeekMenu(weekStartDate.value || null)
    menus.value = res.data || []
    if (menus.value.length > 0) {
      status.value = menus.value[0].status
      if (!weekStartDate.value) {
        weekStartDate.value = menus.value[0].weekStartDate
      }
    } else {
      status.value = 'draft'
    }
  } finally {
    loading.value = false
  }
}

const handleGenerate = () => {
  ElMessageBox.confirm('将重新生成本周食谱（覆盖当前草稿），确定吗？', '提示', { type: 'warning' })
    .then(async () => {
      const res = await generateWeekMenu(weekStartDate.value || null)
      const warnings = res.data.warnings || []
      ElMessage.success(`生成完成，共 ${res.data.totalCount} 条`)
      if (warnings.length > 0) {
        ElMessageBox.alert(warnings.join('\n'), '生成警告', { type: 'warning' })
      }
      loadData()
    })
    .catch(() => {})
}

const handlePublish = () => {
  ElMessageBox.confirm('确认发布本周食谱吗？发布后前端可见。', '提示', { type: 'warning' })
    .then(async () => {
      await publishWeekMenu(weekStartDate.value || null)
      ElMessage.success('发布成功')
      loadData()
    })
    .catch(() => {})
}

// ---------- 编辑单元格 ----------
const replaceVisible = ref(false)
const selectedDish = ref(null)
const candidateDishes = ref([])
const editingCell = ref(null)
const editingRow = ref(null)
const editingCategory = ref('')

const openReplace = async (cell, category) => {
  editingCell.value = cell
  editingCategory.value = category
  const res = await listDishByCategory(category)
  candidateDishes.value = res.data || []
  selectedDish.value = cell.dishId
  replaceVisible.value = true
}

const openAdd = async (row, category) => {
  editingCell.value = null
  editingRow.value = row
  editingCategory.value = category
  const res = await listDishByCategory(category)
  candidateDishes.value = res.data || []
  selectedDish.value = null
  replaceVisible.value = true
}

const confirmReplace = async () => {
  if (!selectedDish.value) {
    ElMessage.warning('请选择菜品')
    return
  }
  const target = editingCell.value || editingRow.value
  const payload = {
    weekStartDate: weekStartDate.value || target.weekStartDate,
    dayOfWeek: editingCell.value ? editingCell.value.dayOfWeek : editingRow.value.day,
    mealType: editingCell.value ? editingCell.value.mealType : editingRow.value.meal,
    category: editingCategory.value,
    dishId: selectedDish.value
  }
  try {
    await editWeekCell(payload)
    ElMessage.success('保存成功')
    replaceVisible.value = false
    loadData()
  } catch (e) {}
}

const handleRemoveCell = (cell) => {
  ElMessageBox.confirm('确定删除该菜品吗？', '提示', { type: 'warning' })
    .then(async () => {
      await editWeekCell({
        weekStartDate: cell.weekStartDate,
        dayOfWeek: cell.dayOfWeek,
        mealType: cell.mealType,
        category: cell.category,
        dishId: null
      })
      ElMessage.success('已删除')
      loadData()
    })
    .catch(() => {})
}

const handleExport = async () => {
  const res = await exportWeekMenu(weekStartDate.value || null)
  const blob = new Blob([res.data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `周食谱_${weekStartDate.value || ''}.xlsx`
  a.click()
  URL.revokeObjectURL(url)
}

onMounted(loadData)
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.left {
  display: flex;
  gap: 10px;
  align-items: center;
}
.cell {
  padding: 4px 0;
  border-bottom: 1px dashed #eee;
}
.cell-name {
  font-weight: 500;
}
.cell-actions {
  display: flex;
  gap: 4px;
}
</style>
