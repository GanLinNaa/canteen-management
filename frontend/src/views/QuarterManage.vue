<template>
  <div class="page-container">
    <!-- 顶部统计卡片 -->
    <div class="stat-cards">
      <div class="stat-card">
        <div class="stat-icon" style="background: #fdf0e0; color: #e6a23c">
          <el-icon><Collection /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-num">{{ quarters.length }}</div>
          <div class="stat-label">季度总数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: #e8f4ff; color: #409eff">
          <el-icon><Calendar /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-num">{{ totalWeeks }}</div>
          <div class="stat-label">覆盖周数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: #e7f8ee; color: #67c23a">
          <el-icon><Select /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-num">{{ totalPublishedWeeks }}</div>
          <div class="stat-label">已发布周数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: #fdeeee; color: #f56c6c">
          <el-icon><Coin /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-num">¥{{ totalCost }}</div>
          <div class="stat-label">季度成本合计</div>
        </div>
      </div>
    </div>

    <el-card>
      <div class="toolbar">
        <div>
          <h3 class="page-title">季度管理</h3>
          <p class="desc">配置季度起止周，可批量生成、一键发布并导出整个季度的周食谱</p>
        </div>
        <el-button type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon>新建季度
        </el-button>
      </div>

      <el-empty
        v-if="!loading && quarters.length === 0"
        description="还没有季度，点击「新建季度」选择起始周和结束周"
      />

      <div v-loading="loading" class="quarter-list">
        <div v-for="q in quarters" :key="q.id" class="quarter-card">
          <!-- 头部 -->
          <div class="q-head">
            <div class="q-title-wrap">
              <span class="q-name">{{ q.name }}</span>
              <span class="q-range">{{ q.startWeekDate }} ~ {{ endOfWeek(q.endWeekDate) }}</span>
              <el-tag v-if="q.weekCount > 0 && q.publishedWeeks === q.weekCount" type="success" size="small" effect="dark">全部发布</el-tag>
              <el-tag v-else-if="q.draftWeeks > 0" type="warning" size="small">有草稿待发布</el-tag>
              <el-tag v-else-if="q.emptyWeeks === q.weekCount" type="info" size="small">未生成</el-tag>
              <el-tag v-else type="primary" size="small" plain>进行中</el-tag>
            </div>
            <div class="q-actions">
              <el-button size="small" @click="openWeek(q.startWeekDate)">
                <el-icon><Calendar /></el-icon>查看周食谱
              </el-button>
              <el-button size="small" type="primary" plain @click="handleGenerate(q)"
                         :loading="busyKey === q.id + '-generate'" :disabled="!!busyKey">
                <el-icon v-if="busyKey !== q.id + '-generate'"><Refresh /></el-icon>生成季度食谱
              </el-button>
              <el-button size="small" type="success" plain :disabled="q.draftWeeks === 0 || !!busyKey" @click="handlePublish(q)"
                         :loading="busyKey === q.id + '-publish'">
                <el-icon v-if="busyKey !== q.id + '-publish'"><Promotion /></el-icon>一键发布
              </el-button>
              <el-button v-if="q.publishedWeeks > 0" size="small" type="warning" plain @click="handleUnpublish(q)"
                         :loading="busyKey === q.id + '-unpublish'" :disabled="!!busyKey">
                <el-icon v-if="busyKey !== q.id + '-unpublish'"><RefreshLeft /></el-icon>撤回发布
              </el-button>
              <el-button size="small" plain @click="handleExport(q)">
                <el-icon><Download /></el-icon>导出
              </el-button>
              <el-button size="small" link type="primary" @click="openEdit(q)">编辑</el-button>
              <el-button size="small" link type="danger" @click="handleDelete(q)">删除</el-button>
            </div>
          </div>

          <p v-if="q.remark" class="q-remark">{{ q.remark }}</p>

          <!-- 统计与进度 -->
          <div class="q-stats">
            <span>共 <b>{{ q.weekCount }}</b> 周</span>
            <span class="ok">已发布 <b>{{ q.publishedWeeks }}</b></span>
            <span class="warn">草稿 <b>{{ q.draftWeeks }}</b></span>
            <span class="muted">未生成 <b>{{ q.emptyWeeks }}</b></span>
            <span>菜品 <b>{{ q.totalDishes }}</b> 道</span>
            <span class="cost">成本合计 <b>¥{{ q.totalCost }}</b></span>
          </div>
          <div class="progress-bar">
            <div class="seg published" :style="{ width: pct(q.publishedWeeks, q.weekCount) }"></div>
            <div class="seg draft" :style="{ width: pct(q.draftWeeks, q.weekCount) }"></div>
          </div>

          <!-- 周状态徽章：点击进入对应周的周食谱 -->
          <div class="week-chips">
            <div
              v-for="w in q.weeks"
              :key="w.weekStartDate"
              class="week-chip"
              :class="w.status"
              :title="`第${w.weekNo}周 ${w.weekStartDate}~${w.weekEndDate}  ${statusText(w.status)}  菜品 ${w.dishCount} 道  成本 ¥${w.cost}`"
              @click="openWeek(w.weekStartDate)"
            >
              <div class="chip-no">第{{ w.weekNo }}周</div>
              <div class="chip-date">{{ w.weekStartDate.slice(5) }}</div>
              <div class="chip-status">{{ statusText(w.status) }}</div>
            </div>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 新建/编辑季度弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑季度' : '新建季度'"
      width="540px"
      destroy-on-close
      :close-on-click-modal="false"
    >
      <el-form :model="form" :rules="formRules" ref="formRef" label-width="90px">
        <el-form-item label="季度名称" prop="name">
          <el-input v-model="form.name" placeholder="如：2027年第一季度" maxlength="64" show-word-limit />
        </el-form-item>
        <el-form-item label="起始周" prop="startWeekDate">
          <el-date-picker
            v-model="form.startWeekDate"
            type="week"
            format="YYYY [年] 第 ww 周"
            value-format="YYYY-MM-DD"
            :clearable="false"
            placeholder="选择起始周"
            style="width: 100%"
            @change="onStartChange"
          />
          <div v-if="form.startWeekDate" class="field-tip">对齐周一：{{ form.startWeekDate }}</div>
        </el-form-item>
        <el-form-item label="结束周" prop="endWeekDate">
          <el-date-picker
            v-model="form.endWeekDate"
            type="week"
            format="YYYY [年] 第 ww 周"
            value-format="YYYY-MM-DD"
            :clearable="false"
            placeholder="选择结束周"
            style="width: 100%"
            @change="onEndChange"
          />
          <div v-if="form.endWeekDate" class="field-tip">对齐周一：{{ form.endWeekDate }}</div>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="255" placeholder="备注（选填）" />
        </el-form-item>
        <el-alert v-if="previewWeeks > 0" type="info" :closable="false" show-icon>
          该季度共 <b>{{ previewWeeks }}</b> 周（{{ form.startWeekDate }} 至 {{ endOfWeek(form.endWeekDate) }}）
        </el-alert>
        <el-alert v-else-if="rangeError" type="error" :closable="false" show-icon :title="rangeError" />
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
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getQuarterList, createQuarter, updateQuarter, deleteQuarter,
  generateQuarter, publishQuarter, unpublishQuarter, exportQuarter
} from '../api'

const router = useRouter()

const quarters = ref([])
const loading = ref(false)
const saving = ref(false)
const busyKey = ref('')
const dialogVisible = ref(false)
const formRef = ref()

const form = reactive({
  id: null,
  name: '',
  startWeekDate: '',
  endWeekDate: '',
  remark: ''
})

const formRules = {
  name: [{ required: true, message: '请输入季度名称', trigger: 'blur' }],
  startWeekDate: [{ required: true, message: '请选择起始周', trigger: 'change' }],
  endWeekDate: [{ required: true, message: '请选择结束周', trigger: 'change' }]
}

// ---------- 汇总统计 ----------
const totalWeeks = computed(() => quarters.value.reduce((s, q) => s + (q.weekCount || 0), 0))
const totalPublishedWeeks = computed(() => quarters.value.reduce((s, q) => s + (q.publishedWeeks || 0), 0))
const totalCost = computed(() => {
  const sum = quarters.value.reduce((s, q) => s + Number(q.totalCost || 0), 0)
  return sum.toFixed(2)
})

// ---------- 日期工具 ----------
const parseDate = (val) => {
  if (!val) return null
  if (val instanceof Date) return new Date(val.getFullYear(), val.getMonth(), val.getDate())
  const s = String(val).slice(0, 10)
  const parts = s.split('-').map(Number)
  if (parts.length !== 3 || parts.some((n) => Number.isNaN(n))) return null
  return new Date(parts[0], parts[1] - 1, parts[2])
}
const formatDate = (date) => {
  if (!date) return ''
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}
const getMonday = (date) => {
  const d = new Date(date)
  const day = d.getDay() || 7
  d.setDate(d.getDate() - day + 1)
  return d
}
const endOfWeek = (mondayStr) => {
  const d = parseDate(mondayStr)
  if (!d) return ''
  d.setDate(d.getDate() + 6)
  return formatDate(d)
}
const pct = (n, total) => (total > 0 ? ((n / total) * 100).toFixed(1) + '%' : '0%')
const statusText = (s) => ({ published: '已发布', draft: '草稿', empty: '未生成' }[s] || s)

// 预览季度周数
const previewWeeks = computed(() => {
  const s = parseDate(form.startWeekDate)
  const e = parseDate(form.endWeekDate)
  if (!s || !e) return 0
  const sm = getMonday(s)
  const em = getMonday(e)
  if (em < sm) return 0
  const weeks = Math.round((em - sm) / (7 * 86400000)) + 1
  return weeks > 60 ? 0 : weeks
})
const rangeError = computed(() => {
  const s = parseDate(form.startWeekDate)
  const e = parseDate(form.endWeekDate)
  if (!s || !e) return ''
  const sm = getMonday(s)
  const em = getMonday(e)
  if (em < sm) return '结束周不能早于起始周'
  if (previewWeeks.value === 0) return '单个季度最多支持 60 周'
  return ''
})

const onStartChange = (val) => {
  const d = parseDate(val)
  if (d) form.startWeekDate = formatDate(getMonday(d))
}
const onEndChange = (val) => {
  const d = parseDate(val)
  if (d) form.endWeekDate = formatDate(getMonday(d))
}

// ---------- 数据加载 ----------
const loadData = async () => {
  loading.value = true
  try {
    const res = await getQuarterList()
    quarters.value = res.data || []
  } finally {
    loading.value = false
  }
}

// ---------- 新建 / 编辑 ----------
const openCreate = () => {
  Object.assign(form, { id: null, name: '', startWeekDate: '', endWeekDate: '', remark: '' })
  dialogVisible.value = true
}

const openEdit = (q) => {
  Object.assign(form, {
    id: q.id,
    name: q.name,
    startWeekDate: q.startWeekDate,
    endWeekDate: q.endWeekDate,
    remark: q.remark || ''
  })
  dialogVisible.value = true
}

const handleSave = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    if (rangeError.value) {
      ElMessage.warning(rangeError.value)
      return
    }
    const start = parseDate(form.startWeekDate)
    const end = parseDate(form.endWeekDate)
    const payload = {
      id: form.id,
      name: form.name,
      startWeekDate: formatDate(getMonday(start)),
      endWeekDate: formatDate(getMonday(end)),
      remark: form.remark
    }
    saving.value = true
    try {
      if (form.id) {
        await updateQuarter(payload)
        ElMessage.success('修改成功')
      } else {
        await createQuarter(payload)
        ElMessage.success('创建成功')
      }
      dialogVisible.value = false
      loadData()
    } catch (e) {
      // 错误提示由拦截器统一处理
    } finally {
      saving.value = false
    }
  })
}

const handleDelete = (q) => {
  ElMessageBox.confirm(
    `确定删除季度「${q.name}」吗？仅删除季度配置，已生成的周食谱会保留。`,
    '删除确认',
    { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
  )
    .then(async () => {
      try {
        await deleteQuarter(q.id)
        ElMessage.success('删除成功')
        loadData()
      } catch (e) {}
    })
    .catch(() => {})
}

// ---------- 批量生成 / 发布 / 导出 ----------
const handleGenerate = (q) => {
  const tip = q.skippedPublishedHint || ''
  ElMessageBox.confirm(
    `将为「${q.name}」全部 ${q.weekCount} 周生成食谱（草稿会重新生成，已发布的周自动跳过）${tip}，确定继续吗？`,
    '生成季度食谱',
    { type: 'warning', confirmButtonText: '生成', cancelButtonText: '取消' }
  )
    .then(async () => {
      busyKey.value = q.id + '-generate'
      try {
        const res = await generateQuarter(q.id)
        const d = res.data
        ElMessage.success(
          `生成完成：共 ${d.weekCount} 周，生成 ${d.generatedWeeks} 周${
            d.skippedPublishedWeeks > 0 ? `，跳过已发布 ${d.skippedPublishedWeeks} 周` : ''
          }，共 ${d.totalDishes} 道菜`
        )
        if (d.warnings && d.warnings.length > 0) {
          ElMessageBox.alert(d.warnings.join('\n'), '生成警告（菜品不足）', {
            type: 'warning',
            customStyle: { whiteSpace: 'pre-wrap' }
          })
        }
        await loadData()
      } catch (e) {
      } finally {
        busyKey.value = ''
      }
    })
    .catch(() => {})
}

const handlePublish = (q) => {
  ElMessageBox.confirm(
    `将发布「${q.name}」中 ${q.draftWeeks} 周的草稿食谱，发布后不可再编辑，确定吗？`,
    '一键发布',
    { type: 'warning', confirmButtonText: '发布', cancelButtonText: '取消' }
  )
    .then(async () => {
      busyKey.value = q.id + '-publish'
      try {
        const res = await publishQuarter(q.id)
        ElMessage.success(`已发布 ${res.data} 周`)
        await loadData()
      } catch (e) {
      } finally {
        busyKey.value = ''
      }
    })
    .catch(() => {})
}

const handleUnpublish = (q) => {
  ElMessageBox.confirm(
    `将把「${q.name}」中已发布的 ${q.publishedWeeks} 周撤回为草稿，撤回后可继续编辑或重新生成，确定吗？`,
    '撤回发布',
    { type: 'warning', confirmButtonText: '撤回', cancelButtonText: '取消' }
  )
    .then(async () => {
      busyKey.value = q.id + '-unpublish'
      try {
        const res = await unpublishQuarter(q.id)
        ElMessage.success(`已撤回 ${res.data} 周`)
        await loadData()
      } catch (e) {
      } finally {
        busyKey.value = ''
      }
    })
    .catch(() => {})
}

const handleExport = async (q) => {
  const res = await exportQuarter(q.id)
  const blob = new Blob([res.data], {
    type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
  })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `季度食谱_${q.name}.xlsx`
  a.click()
  URL.revokeObjectURL(url)
}

// ---------- 跳转到周食谱 ----------
const openWeek = (weekStartDate) => {
  router.push({ path: '/week-menu', query: { week: weekStartDate } })
}

onMounted(loadData)
</script>

<style scoped>
/* 统计卡片（与菜品管理页风格一致） */
.stat-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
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
  flex-shrink: 0;
}
.stat-num {
  font-size: 24px;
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

/* 季度卡片 */
.quarter-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.quarter-card {
  border: 1px solid #ebeef5;
  border-radius: 10px;
  padding: 16px 18px;
  transition: box-shadow 0.2s;
}
.quarter-card:hover {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.06);
}
.q-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}
.q-title-wrap {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.q-name {
  font-size: 17px;
  font-weight: 700;
  color: #303133;
}
.q-range {
  color: #909399;
  font-size: 13px;
  background: #f5f7fa;
  padding: 2px 10px;
  border-radius: 4px;
}
.q-actions {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}
.q-remark {
  color: #909399;
  font-size: 13px;
  margin-top: 8px;
}

.q-stats {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
  margin-top: 12px;
  font-size: 13px;
  color: #606266;
}
.q-stats b {
  font-size: 15px;
  color: #303133;
}
.q-stats .ok b {
  color: #67c23a;
}
.q-stats .warn b {
  color: #e6a23c;
}
.q-stats .muted b {
  color: #909399;
}
.q-stats .cost b {
  color: #f56c6c;
}

.progress-bar {
  height: 8px;
  background: #f0f2f5;
  border-radius: 4px;
  overflow: hidden;
  display: flex;
  margin: 12px 0;
}
.seg {
  height: 100%;
  transition: width 0.3s;
}
.seg.published {
  background: #67c23a;
}
.seg.draft {
  background: #e6a23c;
}

/* 周状态徽章 */
.week-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}
.week-chip {
  width: 88px;
  padding: 6px 8px;
  border-radius: 8px;
  text-align: center;
  cursor: pointer;
  border: 1px solid transparent;
  transition: transform 0.15s, box-shadow 0.15s;
}
.week-chip:hover {
  transform: translateY(-2px);
  box-shadow: 0 3px 10px rgba(0, 0, 0, 0.1);
}
.week-chip.empty {
  background: #f5f7fa;
  border-color: #e4e7ed;
  color: #909399;
}
.week-chip.draft {
  background: #fdf6ec;
  border-color: #f3d19e;
  color: #b88230;
}
.week-chip.published {
  background: #f0f9eb;
  border-color: #b3e19d;
  color: #529b2e;
}
.chip-no {
  font-size: 13px;
  font-weight: 600;
}
.chip-date {
  font-size: 11px;
  opacity: 0.85;
  margin: 2px 0;
}
.chip-status {
  font-size: 11px;
}

.field-tip {
  color: #909399;
  font-size: 12px;
  margin-top: 2px;
  width: 100%;
}

@media (max-width: 1000px) {
  .stat-cards {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
