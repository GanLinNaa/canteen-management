<template>
  <div class="page-container">
    <el-card>
      <!-- 工具栏 -->
      <div class="toolbar">
        <div class="toolbar-left">
          <el-date-picker
            v-model="weekStartDate"
            type="week"
            format="YYYY [年] 第 ww 周"
            value-format="YYYY-MM-DD"
            :clearable="false"
            placeholder="选择周"
            @change="onWeekChange"
          />
          <span v-if="dayList.length" class="week-range">{{ dayList[0].date }} 至 {{ dayList[6].date }}</span>
          <el-button-group>
            <el-button @click="prevWeek"><el-icon><ArrowLeft /></el-icon>上周</el-button>
            <el-button @click="nextWeek"><el-icon><ArrowRight /></el-icon>下周</el-button>
          </el-button-group>
        </div>
        <div class="toolbar-right">
          <el-tag :type="status === 'published' ? 'success' : 'warning'" effect="dark" size="large" class="status-tag">
            {{ status === 'published' ? '已发布' : '草稿' }}
          </el-tag>
          <el-button @click="handleGenerate" :disabled="status === 'published' || generating" :loading="generating">
            <el-icon v-if="!generating"><Refresh /></el-icon>生成该周食谱
          </el-button>
          <el-button v-if="status === 'published'" type="warning" plain @click="handleUnpublish" :loading="publishing">
            <el-icon v-if="!publishing"><RefreshLeft /></el-icon>撤回发布
          </el-button>
          <el-button type="success" @click="handlePublish" :disabled="status === 'published' || menus.length === 0 || publishing" :loading="publishing">
            <el-icon v-if="!publishing"><Promotion /></el-icon>确认发布
          </el-button>
          <el-button type="primary" plain @click="handleExport">
            <el-icon><Download /></el-icon>导出 Excel
          </el-button>
        </div>
      </div>

      <!-- 成本汇总条 -->
      <div v-if="menus.length" class="summary-bar">
        <span class="sum-item">本周共 <b>{{ menus.length }}</b> 道菜</span>
        <span class="sum-item">预计总成本 <b class="cost">¥{{ totalCost }}</b></span>
        <span class="sum-item">日均成本 <b class="cost">¥{{ avgCost }}</b></span>
      </div>

      <el-alert
        v-if="menus.length === 0 && !loading"
        type="info"
        :closable="false"
        show-icon
        class="empty-alert"
        title="该周暂无食谱数据，点击「生成该周食谱」自动生成，或通过周选择器 / 上周下周切换其他周。"
      />

      <!-- 周食谱网格：行 = 餐次，列 = 星期 -->
      <div v-loading="loading" class="menu-grid">
        <table class="menu-table">
          <thead>
            <tr>
              <th class="corner-cell"></th>
              <th v-for="d in dayList" :key="d.day" class="day-cell" :class="{ 'today-cell': d.isToday }">
                <div class="day-name">{{ d.label }}</div>
                <div class="day-date">{{ d.date }}</div>
                <div v-if="menus.length" class="day-cost">¥{{ dayCost(d.day) }}</div>
              </th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="meal in meals" :key="meal.type">
              <td class="meal-cell">
                <el-icon class="meal-icon" :class="meal.iconClass"><component :is="meal.icon" /></el-icon>
                <span>{{ meal.label }}</span>
              </td>
              <td v-for="d in dayList" :key="d.day" class="grid-cell">
                <div class="cell-content">
                  <div v-for="dish in cellDishes(d.day, meal.type)" :key="dish.id" class="dish-item" :class="dish.category"
                       :title="`${dish.dishName}（${dish.category}） ¥${dish.price}`">
                    <div class="dish-info">
                      <span class="dish-name">{{ dish.dishName }}</span>
                      <span class="dish-category">{{ dish.category }}</span>
                    </div>
                    <div v-if="status !== 'published'" class="dish-actions">
                      <el-icon class="action-icon" title="替换" @click="openReplace(dish, dish.category)"><Switch /></el-icon>
                      <el-icon class="action-icon danger" title="删除" @click="handleRemoveCell(dish)"><Close /></el-icon>
                    </div>
                  </div>
                  <el-button v-if="cellDishes(d.day, meal.type).length === 0 && status !== 'published'" class="add-dish-btn" text @click="openAdd(d.day, meal.type)">
                    <el-icon><Plus /></el-icon>
                  </el-button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- 图例 -->
      <div class="legend">
        <span class="legend-item"><span class="legend-dot" style="background: #f56c6c"></span>荤</span>
        <span class="legend-item"><span class="legend-dot" style="background: #e6a23c"></span>半荤</span>
        <span class="legend-item"><span class="legend-dot" style="background: #67c23a"></span>素</span>
        <span class="legend-item"><span class="legend-dot" style="background: #909399"></span>汤</span>
      </div>
    </el-card>

    <!-- 选择菜品弹窗 -->
    <el-dialog v-model="replaceVisible" :title="editingDish ? '替换菜品' : '新增菜品'" width="480px" destroy-on-close>
      <div class="replace-tip">
        <el-tag size="small" :type="categoryTagType(editingCategory)">{{ editingCategory }}</el-tag>
        <span class="tip-text">仅显示该类别下的菜品</span>
      </div>
      <el-select v-model="selectedDish" filterable placeholder="搜索并选择菜品" style="width: 100%" size="large">
        <el-option v-for="d in candidateDishes" :key="d.id" :label="d.name" :value="d.id">
          <span>{{ d.name }}</span>
          <span class="option-price">¥{{ d.price }}</span>
        </el-option>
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
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getWeekMenu, generateWeekMenu, editWeekCell,
  publishWeekMenu, unpublishWeekMenu, exportWeekMenu, listDishByCategory
} from '../api'

const route = useRoute()

const categories = ['荤', '半荤', '素', '汤']
const meals = [
  { type: '早', label: '早餐', icon: 'Sunrise' },
  { type: '中', label: '午餐', icon: 'Sunny' },
  { type: '晚', label: '晚餐', icon: 'Moon' }
]
const dayNames = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']

const weekStartDate = ref('')
const menus = ref([])
const loading = ref(false)
const generating = ref(false)
const publishing = ref(false)
const status = ref('draft')

// 本周成本统计（菜单项 price 由后端返回）
const totalCost = computed(() => {
  return menus.value.reduce((sum, m) => sum + (Number(m.price) || 0), 0).toFixed(2)
})
const avgCost = computed(() => (Number(totalCost.value) / 7).toFixed(2))
const dayCost = (day) => {
  return menus.value
    .filter((m) => m.dayOfWeek === day)
    .reduce((sum, m) => sum + (Number(m.price) || 0), 0)
    .toFixed(2)
}

// 由 weekStartDate 推导出 7 天日期列表
const dayList = computed(() => {
  const start = parseDate(weekStartDate.value)
  if (!start) return []
  const todayStr = formatDate(new Date())
  return dayNames.map((name, i) => {
    const d = new Date(start)
    d.setDate(start.getDate() + i)
    return {
      day: i + 1,
      label: name,
      date: formatDate(d),
      isToday: formatDate(d) === todayStr
    }
  })
})

// 取某天某餐次某类别的菜品
const cellDishes = (day, meal) => {
  return menus.value.filter((m) => m.dayOfWeek === day && m.mealType === meal)
}

const parseDate = (val) => {
  if (!val) return null
  // 兼容 Date 对象与 'YYYY-MM-DD' 字符串两种入参
  if (val instanceof Date) {
    return new Date(val.getFullYear(), val.getMonth(), val.getDate())
  }
  const s = String(val).slice(0, 10)
  const parts = s.split('-').map(Number)
  if (parts.length !== 3 || parts.some((n) => Number.isNaN(n))) return null
  const [y, m, d] = parts
  return new Date(y, m - 1, d)
}

const formatDate = (date) => {
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

// 周一日期
const getMonday = (date) => {
  const d = new Date(date)
  const day = d.getDay() || 7
  d.setDate(d.getDate() - day + 1)
  return d
}

const prevWeek = () => {
  const start = parseDate(weekStartDate.value) || getMonday(new Date())
  start.setDate(start.getDate() - 7)
  weekStartDate.value = formatDate(start)
  loadData()
}

const nextWeek = () => {
  const start = parseDate(weekStartDate.value) || getMonday(new Date())
  start.setDate(start.getDate() + 7)
  weekStartDate.value = formatDate(start)
  loadData()
}

const onWeekChange = (val) => {
  const d = parseDate(val)
  if (!d) return
  // 无论选中周几，都对齐到该周周一
  weekStartDate.value = formatDate(getMonday(d))
  loadData()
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
  const range = dayList.value.length ? `${dayList.value[0].date} 至 ${dayList.value[6].date}` : ''
  const hasData = menus.value.length > 0
  ElMessageBox.confirm(
    `将为 ${range} 生成食谱${hasData ? '（将覆盖当前草稿）' : ''}，确定吗？`,
    '生成食谱',
    { type: 'warning', confirmButtonText: '生成', cancelButtonText: '取消' }
  )
    .then(async () => {
      generating.value = true
      try {
        const res = await generateWeekMenu(weekStartDate.value || null)
        const data = res.data
        if (data.weekStartDate) {
          weekStartDate.value = data.weekStartDate
        }
        const warnings = data.warnings || []
        ElMessage.success(`生成完成，共 ${data.totalCount} 道菜`)
        if (warnings.length > 0) {
          ElMessageBox.alert(warnings.join('\n'), '生成警告（菜品不足）', { type: 'warning' })
        }
        await loadData()
      } catch (e) {
      } finally {
        generating.value = false
      }
    })
    .catch(() => {})
}

const handlePublish = () => {
  ElMessageBox.confirm('确认发布本周食谱吗？发布后不可再编辑（可撤回发布）。', '发布确认', { type: 'warning', confirmButtonText: '发布', cancelButtonText: '取消' })
    .then(async () => {
      publishing.value = true
      try {
        await publishWeekMenu(weekStartDate.value || null)
        ElMessage.success('发布成功')
        await loadData()
      } catch (e) {
      } finally {
        publishing.value = false
      }
    })
    .catch(() => {})
}

const handleUnpublish = () => {
  ElMessageBox.confirm('撤回发布后本周食谱变为草稿，可继续编辑或重新生成，确定吗？', '撤回发布', { type: 'warning', confirmButtonText: '撤回', cancelButtonText: '取消' })
    .then(async () => {
      publishing.value = true
      try {
        await unpublishWeekMenu(weekStartDate.value || null)
        ElMessage.success('已撤回发布')
        await loadData()
      } catch (e) {
      } finally {
        publishing.value = false
      }
    })
    .catch(() => {})
}

const categoryTagType = (c) => {
  const map = { '荤': 'danger', '半荤': 'warning', '素': 'success', '汤': 'info' }
  return map[c] || 'info'
}

// ---------- 编辑单元格 ----------
const replaceVisible = ref(false)
const selectedDish = ref(null)
const candidateDishes = ref([])
const editingDish = ref(null)
const editingDay = ref(0)
const editingMeal = ref('')
const editingCategory = ref('')

const openReplace = async (dish, category) => {
  editingDish.value = dish
  editingDay.value = dish.dayOfWeek
  editingMeal.value = dish.mealType
  editingCategory.value = category
  const res = await listDishByCategory(category)
  candidateDishes.value = res.data || []
  selectedDish.value = dish.dishId
  replaceVisible.value = true
}

const openAdd = async (day, meal) => {
  editingDish.value = null
  editingDay.value = day
  editingMeal.value = meal
  // 新增时需要先选类别，默认荤
  const res = await listDishByCategory('荤')
  candidateDishes.value = res.data || []
  selectedDish.value = null
  editingCategory.value = '荤'
  replaceVisible.value = true
}

const confirmReplace = async () => {
  if (!selectedDish.value) {
    ElMessage.warning('请选择菜品')
    return
  }
  const payload = {
    weekStartDate: weekStartDate.value,
    dayOfWeek: editingDay.value,
    mealType: editingMeal.value,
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

const handleRemoveCell = (dish) => {
  ElMessageBox.confirm(`确定删除「${dish.dishName}」吗？`, '提示', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
    .then(async () => {
      await editWeekCell({
        weekStartDate: dish.weekStartDate,
        dayOfWeek: dish.dayOfWeek,
        mealType: dish.mealType,
        category: dish.category,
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

onMounted(() => {
  // 支持从季度管理页带周日期跳转：/week-menu?week=YYYY-MM-DD
  const weekQuery = route.query.week
  let initial = null
  if (weekQuery) {
    initial = parseDate(String(weekQuery))
  }
  // 未指定周时默认展示本周（即使本周暂无数据，也保证表格 7 列正常显示）
  weekStartDate.value = formatDate(getMonday(initial || new Date()))
  loadData()
})
</script>

<style scoped>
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
.week-range {
  color: #606266;
  font-size: 13px;
  background: #f5f7fa;
  padding: 4px 10px;
  border-radius: 4px;
  white-space: nowrap;
}
.status-tag {
  font-size: 14px;
}
.summary-bar {
  display: flex;
  gap: 24px;
  flex-wrap: wrap;
  background: #fdf6ec;
  border: 1px solid #f5dab1;
  border-radius: 8px;
  padding: 10px 16px;
  margin-bottom: 14px;
  font-size: 13px;
  color: #606266;
}
.sum-item b {
  color: #303133;
  font-size: 15px;
}
.sum-item b.cost {
  color: #f56c6c;
}
.empty-alert {
  margin-bottom: 16px;
}

.menu-grid {
  overflow-x: auto;
}
.menu-table {
  width: 100%;
  border-collapse: collapse;
  min-width: 900px;
}
.menu-table th,
.menu-table td {
  border: 1px solid #ebeef5;
}
.corner-cell {
  width: 70px;
  background: #fafafa;
}
.day-cell {
  background: #fafafa;
  text-align: center;
  padding: 8px 6px;
}
.day-cell.today-cell {
  background: #fdf0e0;
}
.day-name {
  font-weight: 600;
  color: #303133;
  font-size: 14px;
}
.today-cell .day-name {
  color: #e6a23c;
}
.day-date {
  font-size: 12px;
  color: #909399;
}
.day-cost {
  font-size: 12px;
  color: #e6a23c;
  margin-top: 2px;
  font-weight: 600;
}
.meal-cell {
  text-align: center;
  padding: 8px;
  background: #fafafa;
  font-weight: 600;
  color: #303133;
}
.meal-icon {
  margin-right: 4px;
  vertical-align: -2px;
}

.grid-cell {
  height: auto;
  vertical-align: top;
  padding: 8px;
}
.cell-content {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.dish-item {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 4px;
  padding: 4px 8px;
  border-radius: 6px;
  font-size: 12px;
  cursor: default;
  border-left: 3px solid transparent;
}
.dish-item.荤 { background: #fef0f0; border-left-color: #f56c6c; }
.dish-item.半荤 { background: #fdf6ec; border-left-color: #e6a23c; }
.dish-item.素 { background: #f0f9eb; border-left-color: #67c23a; }
.dish-item.汤 { background: #f4f4f5; border-left-color: #909399; }

.dish-info {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
  flex: 1;
  flex-wrap: wrap;
}
.dish-name {
  font-weight: 500;
  color: #303133;
  white-space: normal;
  word-break: break-all;
  line-height: 1.4;
}
.dish-category {
  color: #909399;
  font-size: 11px;
  flex-shrink: 0;
}
.dish-actions {
  display: flex;
  gap: 4px;
  flex-shrink: 0;
  opacity: 0.55;
  transition: opacity 0.15s;
}
.dish-item:hover .dish-actions {
  opacity: 1;
}
.action-icon {
  cursor: pointer;
  color: #409eff;
  font-size: 14px;
}
.action-icon.danger {
  color: #f56c6c;
}
.add-dish-btn {
  width: 100%;
  height: 28px;
  border: 1px dashed #dcdfe6;
  border-radius: 6px;
  color: #909399;
}

.legend {
  display: flex;
  gap: 16px;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid #f0f0f0;
}
.legend-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #606266;
}
.legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}

.replace-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}
.tip-text {
  color: #909399;
  font-size: 13px;
}
.option-price {
  float: right;
  color: #e6a23c;
  font-size: 12px;
}
</style>
