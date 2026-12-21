<template>
  <div class="page-card">
    <div class="filter-bar">
      <el-date-picker
        v-model="query.date"
        type="date"
        value-format="YYYY-MM-DD"
        placeholder="上课日期"
        clearable
        style="width: 150px"
      />
      <el-select v-model="query.courseId" placeholder="课程" clearable filterable style="width: 180px">
        <el-option v-for="item in courses" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>
      <el-input
        v-model="query.mobile"
        placeholder="会员手机号"
        clearable
        style="width: 160px"
        @keyup.enter="search"
      />
      <el-select v-model="query.status" placeholder="预约状态" clearable style="width: 120px">
        <el-option label="已预约" :value="0" />
        <el-option label="已取消" :value="1" />
        <el-option label="已签到" :value="2" />
        <el-option label="爽约" :value="3" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <el-table v-loading="loading" :data="records" empty-text="暂无符合条件的预约">
      <el-table-column label="上课时间" width="190">
        <template #default="{ row }">
          {{ formatDate(row.startTime) }} {{ formatTimeRange(row.startTime, row.endTime) }}
        </template>
      </el-table-column>
      <el-table-column label="课程" min-width="140" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.courseName || '-' }}
          <span v-if="row.courseTypeName" class="muted">（{{ row.courseTypeName }}）</span>
        </template>
      </el-table-column>
      <el-table-column label="教练" width="90">
        <template #default="{ row }">{{ row.coachName || '-' }}</template>
      </el-table-column>
      <el-table-column label="场地" width="120">
        <template #default="{ row }">{{ row.room || '-' }}</template>
      </el-table-column>
      <el-table-column label="会员" min-width="150">
        <template #default="{ row }">
          <div>{{ row.nickname || '-' }}</div>
          <div class="muted">{{ row.mobile || '-' }}</div>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)" size="small">{{ row.statusName }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="预约时间" width="160">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="110" fixed="right">
        <template #default="{ row }">
          <el-button
            type="primary"
            link
            :disabled="row.status !== 0"
            :loading="checkingId === row.bookingId"
            @click="handleCheckin(row)"
          >
            核销签到
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-bar">
      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="loadData"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageBookings } from '@/api/booking'
import { pageCourses } from '@/api/course'
import { checkinByBooking } from '@/api/checkin'
import type { BookingAdminQuery, BookingAdminVO, CourseVO } from '@/api/types'
import { formatDate, formatDateTime, formatTimeRange } from '@/utils/format'

type TagType = 'success' | 'warning' | 'info' | 'primary' | 'danger'

const statusTagType = (status: number): TagType => {
  if (status === 0) return 'primary'
  if (status === 2) return 'success'
  if (status === 3) return 'danger'
  return 'info'
}

const loading = ref(false)
const records = ref<BookingAdminVO[]>([])
const total = ref(0)
const courses = ref<CourseVO[]>([])
const checkingId = ref<number | null>(null)

const query = reactive<BookingAdminQuery>({
  page: 1,
  pageSize: 10,
  date: undefined,
  courseId: undefined,
  mobile: '',
  status: undefined,
})

const loadData = async () => {
  loading.value = true
  try {
    const data = await pageBookings(query)
    records.value = data.records
    total.value = data.total
  } catch {
    // request 层已统一提示
  } finally {
    loading.value = false
  }
}

const loadCourses = async () => {
  try {
    const data = await pageCourses({ page: 1, pageSize: 100 })
    courses.value = data.records
  } catch {
    // request 层已统一提示
  }
}

const search = () => {
  query.page = 1
  loadData()
}

const reset = () => {
  query.date = undefined
  query.courseId = undefined
  query.mobile = ''
  query.status = undefined
  query.page = 1
  loadData()
}

const handleSizeChange = () => {
  query.page = 1
  loadData()
}

const handleCheckin = async (row: BookingAdminVO) => {
  try {
    await ElMessageBox.confirm(
      `确认为「${row.nickname || row.mobile}」核销「${row.courseName}」课程签到？`,
      '课程签到核销',
      { type: 'warning', confirmButtonText: '确认核销', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  checkingId.value = row.bookingId
  try {
    await checkinByBooking(row.bookingId)
    ElMessage.success('核销成功')
    await loadData()
  } catch {
    // request 层已统一提示
  } finally {
    checkingId.value = null
  }
}

onMounted(() => {
  loadData()
  loadCourses()
})
</script>
