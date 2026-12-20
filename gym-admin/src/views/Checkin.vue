<template>
  <div class="page-card">
    <el-tabs v-model="activeTab">
      <!-- 现场核销 -->
      <el-tab-pane label="现场核销" name="booking">
        <div class="entry-card">
          <div class="entry-title">会员入场签到</div>
          <div class="entry-desc">会员到店未预约课程时，报手机号直接登记入场；会校验会员卡状态</div>
          <div class="entry-form">
            <el-input
              v-model="entryMobile"
              placeholder="请输入会员手机号"
              maxlength="11"
              clearable
              style="width: 240px"
              @keyup.enter="handleEntry"
            />
            <el-button type="primary" :loading="entryLoading" @click="handleEntry">入场签到</el-button>
          </div>
        </div>

        <div class="filter-bar">
          <el-date-picker
            v-model="bookingQuery.date"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="上课日期"
            clearable
            style="width: 150px"
          />
          <el-input
            v-model="bookingQuery.mobile"
            placeholder="会员手机号"
            clearable
            style="width: 160px"
            @keyup.enter="searchBookings"
          />
          <el-select v-model="bookingQuery.status" placeholder="预约状态" clearable style="width: 120px">
            <el-option label="已预约" :value="0" />
            <el-option label="已取消" :value="1" />
            <el-option label="已签到" :value="2" />
            <el-option label="爽约" :value="3" />
          </el-select>
          <el-button type="primary" @click="searchBookings">查询</el-button>
          <el-button @click="resetBookings">重置</el-button>
        </div>

        <el-table v-loading="bookingLoading" :data="bookingRecords" empty-text="暂无符合条件的预约">
          <el-table-column label="上课时间" width="190">
            <template #default="{ row }">
              {{ formatDate(row.startTime) }} {{ formatTimeRange(row.startTime, row.endTime) }}
            </template>
          </el-table-column>
          <el-table-column label="课程" min-width="130" show-overflow-tooltip>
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
              <el-tag :type="bookingStatusTagType(row.status)" size="small">{{ row.statusName }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="110" fixed="right">
            <template #default="{ row }">
              <el-button
                type="primary"
                link
                :disabled="row.status !== 0"
                :loading="checkingBookingId === row.bookingId"
                @click="handleCheckinByBooking(row)"
              >
                核销签到
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination-bar">
          <el-pagination
            v-model:current-page="bookingQuery.page"
            v-model:page-size="bookingQuery.pageSize"
            :total="bookingTotal"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="handleBookingSizeChange"
            @current-change="loadBookings"
          />
        </div>
      </el-tab-pane>

      <!-- 签到记录 -->
      <el-tab-pane label="签到记录" name="record">
        <div class="filter-bar">
          <el-input
            v-model="checkinQuery.mobile"
            placeholder="会员手机号"
            clearable
            style="width: 160px"
            @keyup.enter="searchCheckins"
          />
          <el-select v-model="checkinQuery.checkinType" placeholder="签到类型" clearable style="width: 130px">
            <el-option label="课程签到" :value="1" />
            <el-option label="入场" :value="2" />
          </el-select>
          <el-date-picker
            v-model="checkinQuery.date"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="签到日期"
            clearable
            style="width: 150px"
          />
          <el-button type="primary" @click="searchCheckins">查询</el-button>
          <el-button @click="resetCheckins">重置</el-button>
        </div>

        <el-table v-loading="checkinLoading" :data="checkinRecords" empty-text="暂无签到记录">
          <el-table-column label="签到时间" width="160">
            <template #default="{ row }">{{ formatDateTime(row.checkinTime) }}</template>
          </el-table-column>
          <el-table-column label="会员昵称" min-width="110">
            <template #default="{ row }">{{ row.nickname || '-' }}</template>
          </el-table-column>
          <el-table-column label="手机号" width="130">
            <template #default="{ row }">{{ row.mobile || '-' }}</template>
          </el-table-column>
          <el-table-column label="签到类型" width="100">
            <template #default="{ row }">
              <el-tag :type="row.checkinType === 1 ? 'success' : 'primary'" size="small">
                {{ row.checkinTypeName }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="课程" min-width="130" show-overflow-tooltip>
            <template #default="{ row }">{{ row.courseName || '-' }}</template>
          </el-table-column>
          <el-table-column label="教练" width="90">
            <template #default="{ row }">{{ row.coachName || '-' }}</template>
          </el-table-column>
          <el-table-column label="上课时间" width="160">
            <template #default="{ row }">
              {{ row.startTime ? `${formatDate(row.startTime)} ${formatClock(row.startTime)}` : '-' }}
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination-bar">
          <el-pagination
            v-model:current-page="checkinQuery.page"
            v-model:page-size="checkinQuery.pageSize"
            :total="checkinTotal"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="handleCheckinSizeChange"
            @current-change="loadCheckins"
          />
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageBookings } from '@/api/booking'
import { checkinByBooking, checkinEntry, pageCheckins } from '@/api/checkin'
import type { BookingAdminQuery, BookingAdminVO, CheckinQuery, CheckinVO } from '@/api/types'
import { formatClock, formatDate, formatDateTime, formatTimeRange, today } from '@/utils/format'

type TagType = 'success' | 'warning' | 'info' | 'primary' | 'danger'

const activeTab = ref('booking')

const bookingStatusTagType = (status: number): TagType => {
  if (status === 0) return 'primary'
  if (status === 2) return 'success'
  if (status === 3) return 'danger'
  return 'info'
}

// ---------- 入场签到 ----------

const entryMobile = ref('')
const entryLoading = ref(false)

const handleEntry = async () => {
  const mobile = entryMobile.value.trim()
  if (!/^1[3-9]\d{9}$/.test(mobile)) {
    ElMessage.warning('请输入正确的 11 位手机号')
    return
  }
  entryLoading.value = true
  try {
    const data = await checkinEntry(mobile)
    ElMessage.success(`入场签到成功：${data.nickname || data.mobile || mobile}`)
    entryMobile.value = ''
    await Promise.all([loadBookings(), loadCheckins()])
  } catch {
    // request 层已统一提示
  } finally {
    entryLoading.value = false
  }
}

// ---------- 课程预约核销 ----------

const bookingLoading = ref(false)
const bookingRecords = ref<BookingAdminVO[]>([])
const bookingTotal = ref(0)
const checkingBookingId = ref<number | null>(null)

const bookingQuery = reactive<BookingAdminQuery>({
  page: 1,
  pageSize: 10,
  date: today(),
  mobile: '',
  status: 0,
})

const loadBookings = async () => {
  bookingLoading.value = true
  try {
    const data = await pageBookings(bookingQuery)
    bookingRecords.value = data.records
    bookingTotal.value = data.total
  } catch {
    // request 层已统一提示
  } finally {
    bookingLoading.value = false
  }
}

const searchBookings = () => {
  bookingQuery.page = 1
  loadBookings()
}

const resetBookings = () => {
  bookingQuery.date = today()
  bookingQuery.mobile = ''
  bookingQuery.status = 0
  bookingQuery.page = 1
  loadBookings()
}

const handleBookingSizeChange = () => {
  bookingQuery.page = 1
  loadBookings()
}

const handleCheckinByBooking = async (row: BookingAdminVO) => {
  try {
    await ElMessageBox.confirm(
      `确认为「${row.nickname || row.mobile}」核销「${row.courseName}」课程签到？`,
      '课程签到核销',
      { type: 'warning', confirmButtonText: '确认核销', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  checkingBookingId.value = row.bookingId
  try {
    await checkinByBooking(row.bookingId)
    ElMessage.success('核销成功')
    await Promise.all([loadBookings(), loadCheckins()])
  } catch {
    // request 层已统一提示
  } finally {
    checkingBookingId.value = null
  }
}

// ---------- 签到记录 ----------

const checkinLoading = ref(false)
const checkinRecords = ref<CheckinVO[]>([])
const checkinTotal = ref(0)

const checkinQuery = reactive<CheckinQuery>({
  page: 1,
  pageSize: 10,
  mobile: '',
  checkinType: undefined,
  date: today(),
})

const loadCheckins = async () => {
  checkinLoading.value = true
  try {
    const data = await pageCheckins(checkinQuery)
    checkinRecords.value = data.records
    checkinTotal.value = data.total
  } catch {
    // request 层已统一提示
  } finally {
    checkinLoading.value = false
  }
}

const searchCheckins = () => {
  checkinQuery.page = 1
  loadCheckins()
}

const resetCheckins = () => {
  checkinQuery.mobile = ''
  checkinQuery.checkinType = undefined
  checkinQuery.date = today()
  checkinQuery.page = 1
  loadCheckins()
}

const handleCheckinSizeChange = () => {
  checkinQuery.page = 1
  loadCheckins()
}

onMounted(() => {
  loadBookings()
  loadCheckins()
})
</script>

<style scoped>
.entry-card {
  background: #f9fafb;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 16px 18px;
  margin-bottom: 18px;
}

.entry-title {
  font-size: 15px;
  font-weight: 600;
  color: #111827;
}

.entry-desc {
  margin-top: 4px;
  font-size: 12px;
  color: #6b7280;
}

.entry-form {
  display: flex;
  gap: 10px;
  margin-top: 12px;
}
</style>
