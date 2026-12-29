<template>
  <div class="page-container">
    <el-card>
      <div class="toolbar">
        <div>
          <h3 class="page-title">菜品抽取规则</h3>
          <p class="desc">配置每个餐次、每个类别应抽取的菜品数量（0 表示不抽取该类别）</p>
          <p class="preview-line">按当前配置：每天约 <b>{{ dailyTotal }}</b> 道菜，每周约 <b>{{ weeklyTotal }}</b> 道菜</p>
        </div>
        <el-button type="primary" @click="handleSave" :loading="saving">
          <el-icon v-if="!saving"><Check /></el-icon>保存规则
        </el-button>
      </div>

      <!-- 规则矩阵 -->
      <div class="rule-cards">
        <div v-for="meal in mealRows" :key="meal.mealType" class="rule-card">
          <div class="rule-card-header" :class="meal.mealType">
            <el-icon><component :is="meal.icon" /></el-icon>
            <span class="meal-name">{{ meal.label }}</span>
            <span class="meal-total">{{ meal.total }} 道菜</span>
          </div>
          <div class="rule-card-body">
            <div v-for="c in categories" :key="c" class="rule-row">
              <span class="category-label">
                <span class="category-dot" :style="{ background: categoryColor(c) }"></span>
                {{ c }}
              </span>
              <el-input-number v-model="meal[c]" :min="0" :max="20" controls-position="right" size="small" />
            </div>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getRuleList, saveRule } from '../api'

const categories = ['荤', '半荤', '素', '汤']
const mealMetas = [
  { type: '早', label: '早餐', icon: 'Sunrise' },
  { type: '中', label: '午餐', icon: 'Sunny' },
  { type: '晚', label: '晚餐', icon: 'Moon' }
]

const mealRows = ref([])
const saving = ref(false)

// 每天 / 每周预计菜品数（规则按天应用）
const dailyTotal = computed(() => mealRows.value.reduce((sum, row) => sum + (row.total || 0), 0))
const weeklyTotal = computed(() => dailyTotal.value * 7)

const categoryColor = (c) => {
  const map = { '荤': '#f56c6c', '半荤': '#e6a23c', '素': '#67c23a', '汤': '#909399' }
  return map[c] || '#909399'
}

// 监听各类别数量变化，实时重算每餐总数
watch(
  mealRows,
  (rows) => {
    rows.forEach((row) => {
      row.total = categories.reduce((sum, c) => sum + (row[c] || 0), 0)
    })
  },
  { deep: true }
)

const loadData = async () => {
  const res = await getRuleList()
  const rules = res.data || []
  mealRows.value = mealMetas.map((meal) => {
    const row = reactive({ mealType: meal.type, label: meal.label, icon: meal.icon, total: 0 })
    categories.forEach((c) => {
      const found = rules.find((r) => r.mealType === meal.type && r.category === c)
      row[c] = found ? found.quantity : 0
    })
    return row
  })
}

const handleSave = async () => {
  const rules = []
  mealRows.value.forEach((row) => {
    categories.forEach((c) => {
      rules.push({ mealType: row.mealType, category: c, quantity: row[c] || 0 })
    })
  })
  saving.value = true
  try {
    await saveRule({ rules })
    ElMessage.success('保存成功')
  } catch (e) {
  } finally {
    saving.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 20px;
}
.page-title {
  font-size: 18px;
  color: #303133;
  margin-bottom: 6px;
}
.desc {
  color: #909399;
  font-size: 13px;
}
.preview-line {
  margin-top: 8px;
  font-size: 13px;
  color: #606266;
  background: #fdf6ec;
  border: 1px solid #f5dab1;
  border-radius: 6px;
  padding: 6px 12px;
  display: inline-block;
}
.preview-line b {
  color: #e6a23c;
  font-size: 15px;
}

.rule-cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}
.rule-card {
  border: 1px solid #ebeef5;
  border-radius: 10px;
  overflow: hidden;
}
.rule-card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px 16px;
  color: #fff;
  font-weight: 600;
}
.rule-card-header.早 { background: linear-gradient(135deg, #ffb54d, #ff9800); }
.rule-card-header.中 { background: linear-gradient(135deg, #f57f17, #e65100); }
.rule-card-header.晚 { background: linear-gradient(135deg, #5c6bc0, #3949ab); }
.meal-name {
  font-size: 15px;
}
.meal-total {
  margin-left: auto;
  font-size: 13px;
  background: rgba(255, 255, 255, 0.25);
  padding: 2px 10px;
  border-radius: 12px;
}

.rule-card-body {
  padding: 8px 16px 16px;
}
.rule-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 0;
  border-bottom: 1px solid #f5f5f5;
}
.rule-row:last-child {
  border-bottom: none;
}
.category-label {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #606266;
  font-size: 14px;
}
.category-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}

@media (max-width: 900px) {
  .rule-cards {
    grid-template-columns: 1fr;
  }
}
</style>
