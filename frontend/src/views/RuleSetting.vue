<template>
  <div>
    <el-card>
      <div class="toolbar">
        <span class="desc">配置每个餐次、每个类别应抽取的菜品数量（0 表示不抽取）</span>
        <el-button type="primary" @click="handleSave">保存规则</el-button>
      </div>

      <el-table :data="tableData" border stripe>
        <el-table-column prop="mealType" label="餐次" width="100" />
        <el-table-column v-for="c in categories" :key="c" :label="c" :width="140">
          <template #default="{ row }">
            <el-input-number v-model="row[c]" :min="0" :max="20" controls-position="right" />
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getRuleList, saveRule } from '../api'

const categories = ['荤', '半荤', '素', '汤']
const meals = ['早', '中', '晚']
const tableData = ref([])

const loadData = async () => {
  const res = await getRuleList()
  const rules = res.data || []
  // 构建 餐次 × 类别 的表格
  tableData.value = meals.map((meal) => {
    const row = { mealType: meal }
    categories.forEach((c) => {
      const found = rules.find((r) => r.mealType === meal && r.category === c)
      row[c] = found ? found.quantity : 0
    })
    return row
  })
}

const handleSave = async () => {
  const rules = []
  tableData.value.forEach((row) => {
    categories.forEach((c) => {
      rules.push({ mealType: row.mealType, category: c, quantity: row[c] || 0 })
    })
  })
  try {
    await saveRule({ rules })
    ElMessage.success('保存成功')
  } catch (e) {}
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
.desc {
  color: #666;
  font-size: 14px;
}
</style>
