<template>
  <div class="dashboard">
    <div class="stat-grid" v-loading="loading">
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

    <div class="page-card schedule-card">
      <div class="table-toolbar">
        <div class="card-title">今日排期（{{ todayText }}）</div>
        <div class="quick-actions">
          <el-button @click="router.push('/member')">开卡 / 续费</el-button>
          <el-button @click="router.push('/schedule')">排期管理</el-button>
          <el-button type="primary" @click="router.push('/checkin')">签到核销</el-button>
        </div>
      </div>

      <el-table :data="schedules" v-loading="loading" empty-text="今天暂无排期">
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
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { pageMembers } from '@/api/member'
import { pageCoaches } from '@/api/coach'
import { pageCourses } from '@/api/course'
import { pageSchedules } from '@/api/schedule'
import { pageCheckins } from '@/api/checkin'
import type { ScheduleVO } from '@/api/types'
import { formatTimeRange, today } from '@/utils/format'

const router = useRouter()
const loading = ref(false)
const todayText = today()
const schedules = ref<ScheduleVO[]>([])

const stats = ref({
  members: 0,
  coaches: 0,
  courses: 0,
  schedules: 0,
  checkins: 0,
})

const statCards = computed(() => [
  {
    label: '会员总数',
    value: stats.value.members,
    icon: 'User',
    bg: '#e8f5ee',
    color: '#16a34a',
  },
  {
    label: '在职教练',
    value: stats.value.coaches,
    icon: 'UserFilled',
    bg: '#e8f0fe',
    color: '#2563eb',
  },
  {
    label: '上架课程',
    value: stats.value.courses,
    icon: 'Notebook',
    bg: '#fff4e5',
    color: '#d97706',
  },
  {
    label: '今日排期',
    value: stats.value.schedules,
    icon: 'Calendar',
    bg: '#f3e8ff',
    color: '#7c3aed',
  },
  {
    label: '今日签到',
    value: stats.value.checkins,
    icon: 'CircleCheck',
    bg: '#e6fffb',
    color: '#0d9488',
  },
])

const loadData = async () => {
  loading.value = true
  try {
    const date = today()
    const [memberRes, coachRes, courseRes, scheduleRes, checkinRes] = await Promise.all([
      pageMembers({ page: 1, pageSize: 1 }),
      pageCoaches({ page: 1, pageSize: 1, status: 0 }),
      pageCourses({ page: 1, pageSize: 1, status: 0 }),
      pageSchedules({ page: 1, pageSize: 100, date, status: 0 }),
      pageCheckins({ page: 1, pageSize: 1, date }),
    ])
    stats.value = {
      members: memberRes.total,
      coaches: coachRes.total,
      courses: courseRes.total,
      schedules: scheduleRes.total,
      checkins: checkinRes.total,
    }
    schedules.value = scheduleRes.records
  } catch {
    // request 层已统一提示
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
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
}
</style>
