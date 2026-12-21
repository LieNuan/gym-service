<template>
  <div class="dashboard">
    <div class="stat-grid" v-loading="statsLoading">
      <div v-for="item in statCards" :key="item.label" class="stat-card">
        <div class="stat-icon" :style="{ background: item.bg, color: item.color }">
          <el-icon :size="22"><component :is="item.icon" /></el-icon>
        </div>
        <div>
          <div class="stat-value">{{ item.value }}</div>
          <div class="stat-label">{{ item.label }}</div>
        </div>
      </div>
    </div>

    <div class="chart-grid">
      <div class="page-card chart-card">
        <div class="card-title">近 7 天预约趋势</div>
        <div ref="trendChartRef" class="chart-box"></div>
      </div>
      <div class="page-card chart-card">
        <div class="card-title">会员类型分布</div>
        <div ref="pieChartRef" class="chart-box"></div>
      </div>
    </div>

    <div class="page-card schedule-card">
      <div class="table-toolbar">
        <div class="card-title">今日排期（{{ todayText }}）</div>
        <div class="quick-actions">
          <el-button @click="router.push('/member')">开卡 / 续费</el-button>
          <el-button @click="router.push('/schedule')">排期管理</el-button>
          <el-button type="primary" @click="router.push('/checkin')">签到核销</el-button>
        </div>
      </div>

      <el-table :data="schedules" v-loading="scheduleLoading" empty-text="今天暂无排期">
        <el-table-column label="时间" width="150">
          <template #default="{ row }">{{ formatTimeRange(row.startTime, row.endTime) }}</template>
        </el-table-column>
        <el-table-column prop="courseName" label="课程" min-width="150" />
        <el-table-column label="类型" width="90">
          <template #default="{ row }">
            <el-tag :type="row.courseType === 2 ? 'warning' : 'success'" size="small">
              {{ row.courseTypeName }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="coachName" label="教练" width="110" />
        <el-table-column label="场地" width="140">
          <template #default="{ row }">{{ row.room || '-' }}</template>
        </el-table-column>
        <el-table-column label="预约情况" width="110">
          <template #default="{ row }">{{ row.bookedCount }} / {{ row.capacity }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 0 ? 'success' : 'info'" size="small">
              {{ row.statusName }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { getDashboardStats } from '@/api/dashboard'
import { pageSchedules } from '@/api/schedule'
import type { DashboardStatsVO, ScheduleVO } from '@/api/types'
import { formatTimeRange, today } from '@/utils/format'

const router = useRouter()
const todayText = today()

const statsLoading = ref(false)
const scheduleLoading = ref(false)
const schedules = ref<ScheduleVO[]>([])

const stats = ref<DashboardStatsVO>({
  memberTotal: 0,
  activeMemberCount: 0,
  todayBookingCount: 0,
  todayCheckinCount: 0,
  courseCount: 0,
  bookingTrend: [],
  memberTypeDistribution: [],
})

const statCards = computed(() => [
  {
    label: '会员总数',
    value: stats.value.memberTotal,
    icon: 'User',
    bg: '#e8f5ee',
    color: '#16a34a',
  },
  {
    label: '有效会员',
    value: stats.value.activeMemberCount,
    icon: 'UserFilled',
    bg: '#e8f0fe',
    color: '#2563eb',
  },
  {
    label: '今日预约',
    value: stats.value.todayBookingCount,
    icon: 'Tickets',
    bg: '#fff4e5',
    color: '#d97706',
  },
  {
    label: '今日签到',
    value: stats.value.todayCheckinCount,
    icon: 'CircleCheck',
    bg: '#e6fffb',
    color: '#0d9488',
  },
  {
    label: '上架课程',
    value: stats.value.courseCount,
    icon: 'Notebook',
    bg: '#f3e8ff',
    color: '#7c3aed',
  },
])

// ---------- 图表 ----------

const trendChartRef = ref<HTMLDivElement>()
const pieChartRef = ref<HTMLDivElement>()
let trendChart: echarts.ECharts | null = null
let pieChart: echarts.ECharts | null = null

const renderCharts = () => {
  if (trendChartRef.value) {
    trendChart = trendChart ?? echarts.init(trendChartRef.value)
    trendChart.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: 40, right: 20, top: 24, bottom: 28 },
      xAxis: {
        type: 'category',
        boundaryGap: false,
        data: stats.value.bookingTrend.map((item) => item.date.slice(5)),
      },
      yAxis: { type: 'value', minInterval: 1 },
      series: [
        {
          name: '预约数',
          type: 'line',
          smooth: true,
          symbolSize: 7,
          data: stats.value.bookingTrend.map((item) => item.count),
          itemStyle: { color: '#22c55e' },
          lineStyle: { color: '#22c55e', width: 2 },
          areaStyle: { color: 'rgba(34, 197, 94, 0.12)' },
        },
      ],
    })
  }
  if (pieChartRef.value) {
    pieChart = pieChart ?? echarts.init(pieChartRef.value)
    const hasData = stats.value.memberTypeDistribution.length > 0
    pieChart.setOption({
      tooltip: {
        trigger: 'item',
        formatter: '{b}: {c} 人 ({d}%)',
      },
      legend: { bottom: 0, show: hasData },
      title: {
        show: !hasData,
        text: '暂无会员数据',
        left: 'center',
        top: 'center',
        textStyle: { color: '#9ca3af', fontSize: 14, fontWeight: 'normal' },
      },
      series: [
        {
          name: '会员类型',
          type: 'pie',
          radius: ['42%', '66%'],
          center: ['50%', '45%'],
          avoidLabelOverlap: true,
          label: { formatter: '{b} {c}' },
          data: stats.value.memberTypeDistribution.map((item) => ({
            name: item.memberTypeName,
            value: item.count,
          })),
        },
      ],
    })
  }
}

const handleResize = () => {
  trendChart?.resize()
  pieChart?.resize()
}

const loadData = async () => {
  statsLoading.value = true
  scheduleLoading.value = true
  try {
    const date = today()
    const [statsRes, scheduleRes] = await Promise.all([
      getDashboardStats(),
      pageSchedules({ page: 1, pageSize: 100, date, status: 0 }),
    ])
    stats.value = statsRes
    schedules.value = scheduleRes.records
    await nextTick()
    renderCharts()
  } catch {
    // request 层已统一提示
  } finally {
    statsLoading.value = false
    scheduleLoading.value = false
  }
}

onMounted(() => {
  loadData()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  pieChart?.dispose()
})
</script>

<style scoped>
.stat-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 16px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  background: #ffffff;
  border-radius: 8px;
  padding: 18px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
}

.stat-icon {
  width: 46px;
  height: 46px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.stat-value {
  font-size: 24px;
  font-weight: 700;
  color: #111827;
  line-height: 1.2;
}

.stat-label {
  margin-top: 4px;
  font-size: 13px;
  color: #6b7280;
}

.chart-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 16px;
}

.chart-card {
  min-width: 0;
}

.chart-box {
  width: 100%;
  height: 280px;
  margin-top: 8px;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  color: #111827;
}

.quick-actions {
  display: flex;
  gap: 8px;
}

@media (max-width: 1280px) {
  .stat-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .chart-grid {
    grid-template-columns: 1fr;
  }
}
</style>
