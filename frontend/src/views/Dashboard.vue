<template>
  <div class="page-container" v-loading="loading">
    <!-- 顶部欢迎 -->
    <div class="welcome">
      <div>
        <h2>工作台</h2>
        <p>欢迎回来，{{ userStore.nickname || userStore.username }}，今天也要好好吃饭 🍚</p>
      </div>
      <div class="today">{{ todayText }}</div>
    </div>

    <!-- 统计卡片 -->
    <div class="stat-cards">
      <div class="stat-card clickable" @click="go('/dish')">
        <div class="stat-icon" style="background: #fdf0e0; color: #e6a23c">
          <el-icon><ForkSpoon /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-num">{{ dishStats.total }}</div>
          <div class="stat-label">菜品总数（启用 {{ dishStats.enabled }} / 停用 {{ dishStats.disabled }}）</div>
        </div>
      </div>
      <div class="stat-card clickable" @click="go('/week-menu')">
        <div class="stat-icon" style="background: #e8f4ff; color: #409eff">
          <el-icon><Calendar /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-num">{{ weekMenus.length ? weekMenus.length + ' 道' : '未生成' }}</div>
          <div class="stat-label">本周食谱 · {{ weekRange }}</div>
        </div>
      </div>
      <div class="stat-card clickable" @click="go('/week-menu')">
        <div class="stat-icon" style="background: #fdeeee; color: #f56c6c">
          <el-icon><Coin /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-num">¥{{ weekCost }}</div>
          <div class="stat-label">本周预计成本</div>
        </div>
      </div>
      <div class="stat-card clickable" @click="go('/quarter')">
        <div class="stat-icon" style="background: #e7f8ee; color: #67c23a">
          <el-icon><Collection /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-num" v-if="currentQuarter">{{ currentQuarter.publishedWeeks }}/{{ currentQuarter.weekCount }} 周</div>
          <div class="stat-num" v-else>未配置</div>
          <div class="stat-label">季度发布进度</div>
        </div>
      </div>
    </div>

    <div class="dash-grid">
      <!-- 本周食谱 -->
      <el-card>
        <template #header>
          <div class="card-header">
            <span class="card-title">本周食谱</span>
            <el-tag :type="weekStatus === 'published' ? 'success' : (weekStatus === 'draft' ? 'warning' : 'info')" effect="dark" size="small">
              {{ weekStatusText }}
            </el-tag>
          </div>
        </template>
        <div class="week-brief">
          <div class="week-range-big">{{ weekRange }}</div>
          <div class="week-meta">
            <span>菜品 <b>{{ weekMenus.length }}</b> 道</span>
            <span>预计成本 <b class="cost">¥{{ weekCost }}</b></span>
          </div>
          <div v-if="weekMenus.length === 0" class="week-empty-tip">
            本周还没有生成食谱，可以先去「周食谱」页生成，或配置规则后由定时任务自动生成。
          </div>
        </div>
        <div class="card-actions">
          <el-button type="primary" @click="go('/week-menu')">
            <el-icon><Calendar /></el-icon>{{ weekMenus.length ? '查看 / 编辑周食谱' : '去生成周食谱' }}
          </el-button>
          <el-button @click="go('/rule')">
            <el-icon><Setting /></el-icon>调整抽取规则
          </el-button>
        </div>
      </el-card>

      <!-- 当前季度 -->
      <el-card>
        <template #header>
          <div class="card-header">
            <span class="card-title">季度进度</span>
            <el-button link type="primary" @click="go('/quarter')">管理季度 <el-icon><ArrowRight /></el-icon></el-button>
          </div>
        </template>
        <template v-if="currentQuarter">
          <div class="q-brief">
            <div class="q-name">{{ currentQuarter.name }}</div>
            <div class="q-range">{{ currentQuarter.startWeekDate }} ~ {{ endOfWeek(currentQuarter.endWeekDate) }}</div>
          </div>
          <div class="q-stats">
            <span>共 <b>{{ currentQuarter.weekCount }}</b> 周</span>
            <span class="ok">已发布 <b>{{ currentQuarter.publishedWeeks }}</b></span>
            <span class="warn">草稿 <b>{{ currentQuarter.draftWeeks }}</b></span>
            <span class="muted">未生成 <b>{{ currentQuarter.emptyWeeks }}</b></span>
            <span class="cost">成本 <b>¥{{ currentQuarter.totalCost }}</b></span>
          </div>
          <div class="progress-bar">
            <div class="seg published" :style="{ width: pct(currentQuarter.publishedWeeks, currentQuarter.weekCount) }"></div>
            <div class="seg draft" :style="{ width: pct(currentQuarter.draftWeeks, currentQuarter.weekCount) }"></div>
          </div>
        </template>
        <div v-else class="week-empty-tip">
          还没有包含本周的季度。可以到「季度管理」新建季度，选择起止周后批量生成、发布和导出整个季度的食谱。
        </div>
        <div class="card-actions">
          <el-button type="primary" plain @click="go('/quarter')">
            <el-icon><Collection /></el-icon>{{ currentQuarter ? '进入季度管理' : '去新建季度' }}
          </el-button>
        </div>
      </el-card>
    </div>

    <!-- 快捷入口 -->
    <el-card class="quick-card">
      <template #header>
        <span class="card-title">快捷入口</span>
      </template>
      <div class="quick-grid">
        <div class="quick-item" @click="go('/dish')">
          <div class="quick-icon" style="background: #fdf0e0; color: #e6a23c"><el-icon><ForkSpoon /></el-icon></div>
          <div class="quick-text">
            <div class="quick-name">菜品管理</div>
            <div class="quick-desc">维护菜品、配方与价格</div>
          </div>
        </div>
        <div class="quick-item" @click="go('/rule')">
          <div class="quick-icon" style="background: #f0f9eb; color: #67c23a"><el-icon><Setting /></el-icon></div>
          <div class="quick-text">
            <div class="quick-name">规则设置</div>
            <div class="quick-desc">配置每餐每类抽取数量</div>
          </div>
        </div>
        <div class="quick-item" @click="go('/quarter')">
          <div class="quick-icon" style="background: #e8f4ff; color: #409eff"><el-icon><Collection /></el-icon></div>
          <div class="quick-text">
            <div class="quick-name">季度管理</div>
            <div class="quick-desc">按季度批量生成、发布、导出</div>
          </div>
        </div>
        <div class="quick-item" @click="go('/week-menu')">
          <div class="quick-icon" style="background: #fdeeee; color: #f56c6c"><el-icon><Calendar /></el-icon></div>
          <div class="quick-text">
            <div class="quick-name">周食谱</div>
            <div class="quick-desc">查看编辑、发布与成本统计</div>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getDishStats, getWeekMenu, getQuarterList } from '../api'
import { useUserStore } from '../store/user'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)

const dishStats = reactive({ total: 0, enabled: 0, disabled: 0 })
const weekMenus = ref([])
const quarters = ref([])

const formatDate = (date) => {
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}
const parseDate = (val) => {
  if (!val) return null
  const s = String(val).slice(0, 10)
  const [y, m, d] = s.split('-').map(Number)
  if (!y || !m || !d) return null
  return new Date(y, m - 1, d)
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

const today = new Date()
const currentMonday = getMonday(today)
const todayStr = formatDate(today)
const todayText = `${today.getFullYear()} 年 ${today.getMonth() + 1} 月 ${today.getDate()} 日 · ${['周日', '周一', '周二', '周三', '周四', '周五', '周六'][today.getDay()]}`

const weekRange = computed(() => {
  const sunday = new Date(currentMonday)
  sunday.setDate(currentMonday.getDate() + 6)
  return `${formatDate(currentMonday)} 至 ${formatDate(sunday)}`
})
const weekCost = computed(() => {
  return weekMenus.value.reduce((sum, m) => sum + (Number(m.price) || 0), 0).toFixed(2)
})
const weekStatus = computed(() => {
  if (weekMenus.value.length === 0) return 'empty'
  return weekMenus.value.some((m) => m.status === 'published') ? 'published' : 'draft'
})
const weekStatusText = computed(() => {
  return { published: '已发布', draft: '草稿', empty: '未生成' }[weekStatus.value]
})
const currentQuarter = computed(() => {
  const currentWeek = formatDate(currentMonday)
  // 优先取包含本周的季度；否则取最近的未来季度；再否则取最后一个季度
  const containing = quarters.value.find((q) => q.startWeekDate <= currentWeek && q.endWeekDate >= currentWeek)
  if (containing) return containing
  const upcoming = quarters.value
    .filter((q) => q.startWeekDate > currentWeek)
    .sort((a, b) => a.startWeekDate.localeCompare(b.startWeekDate))[0]
  return upcoming || quarters.value[0] || null
})
const pct = (n, total) => (total > 0 ? ((n / total) * 100).toFixed(1) + '%' : '0%')

const go = (path) => router.push(path)

const loadData = async () => {
  loading.value = true
  try {
    const [dishRes, weekRes, quarterRes] = await Promise.all([
      getDishStats(),
      getWeekMenu(formatDate(currentMonday)),
      getQuarterList()
    ])
    Object.assign(dishStats, dishRes.data || { total: 0, enabled: 0, disabled: 0 })
    weekMenus.value = weekRes.data || []
    quarters.value = quarterRes.data || []
  } catch (e) {
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.welcome {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.welcome h2 {
  font-size: 22px;
  color: #303133;
  margin-bottom: 6px;
}
.welcome p {
  color: #909399;
  font-size: 13px;
}
.today {
  color: #909399;
  font-size: 13px;
  background: #fff;
  padding: 6px 14px;
  border-radius: 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}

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
  gap: 14px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}
.stat-card.clickable {
  cursor: pointer;
  transition: transform 0.15s, box-shadow 0.15s;
}
.stat-card.clickable:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.08);
}
.stat-icon {
  width: 50px;
  height: 50px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  flex-shrink: 0;
}
.stat-num {
  font-size: 22px;
  font-weight: 700;
  color: #303133;
  line-height: 1.3;
}
.stat-label {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}

.dash-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  margin-bottom: 16px;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.card-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
.week-brief {
  padding: 4px 0 12px;
}
.week-range-big {
  font-size: 20px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 10px;
}
.week-meta {
  display: flex;
  gap: 24px;
  color: #606266;
  font-size: 13px;
}
.week-meta b {
  color: #303133;
  font-size: 15px;
}
.week-meta b.cost {
  color: #f56c6c;
}
.week-empty-tip {
  color: #909399;
  font-size: 13px;
  line-height: 1.7;
  padding: 8px 0;
}
.card-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 6px;
}

.q-brief {
  margin-bottom: 10px;
}
.q-name {
  font-size: 17px;
  font-weight: 700;
  color: #303133;
  margin-bottom: 4px;
}
.q-range {
  font-size: 13px;
  color: #909399;
}
.q-stats {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
  font-size: 13px;
  color: #606266;
  margin-bottom: 10px;
}
.q-stats b {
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
  margin-bottom: 12px;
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

.quick-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
}
.quick-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  border: 1px solid #f0f0f0;
  border-radius: 10px;
  cursor: pointer;
  transition: border-color 0.15s, background 0.15s;
}
.quick-item:hover {
  border-color: #f3d19e;
  background: #fdf6ec;
}
.quick-icon {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
}
.quick-name {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.quick-desc {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}

@media (max-width: 1100px) {
  .stat-cards {
    grid-template-columns: repeat(2, 1fr);
  }
  .dash-grid {
    grid-template-columns: 1fr;
  }
  .quick-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
