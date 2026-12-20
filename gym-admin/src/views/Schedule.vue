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
      <el-select v-model="query.courseId" placeholder="课程" clearable filterable style="width: 170px">
        <el-option v-for="item in courses" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>
      <el-select v-model="query.coachId" placeholder="教练" clearable filterable style="width: 140px">
        <el-option v-for="item in coaches" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 110px">
        <el-option label="正常" :value="0" />
        <el-option label="已取消" :value="1" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
      <div style="margin-left: auto; display: flex; gap: 8px">
        <el-button @click="openBatch">批量生成一周排期</el-button>
        <el-button type="primary" @click="openCreate">新增排期</el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="records" empty-text="暂无排期数据">
      <el-table-column label="上课时间" width="190">
        <template #default="{ row }">
          {{ formatDate(row.startTime) }} {{ formatTimeRange(row.startTime, row.endTime) }}
        </template>
      </el-table-column>
      <el-table-column prop="courseName" label="课程" min-width="140" show-overflow-tooltip />
      <el-table-column label="类型" width="80">
        <template #default="{ row }">
          <el-tag :type="row.courseType === 2 ? 'warning' : 'success'" size="small">
            {{ row.courseTypeName }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="coachName" label="教练" width="100" />
      <el-table-column label="场地" width="130">
        <template #default="{ row }">{{ row.room || '-' }}</template>
      </el-table-column>
      <el-table-column label="已约 / 名额" width="110">
        <template #default="{ row }">{{ row.bookedCount }} / {{ row.capacity }}</template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 0 ? 'success' : 'info'" size="small">{{ row.statusName }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="备注" min-width="120" show-overflow-tooltip>
        <template #default="{ row }">{{ row.remark || '-' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button type="danger" link :disabled="row.status !== 0" @click="handleCancel(row)">
            取消排期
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
        @current-change="loadList"
      />
    </div>

    <!-- 新增单条排期 -->
    <el-dialog v-model="createVisible" title="新增排期" width="540px" destroy-on-close>
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-width="96px">
        <el-form-item label="课程" prop="courseId">
          <el-select v-model="createForm.courseId" filterable placeholder="请选择上架课程" style="width: 100%">
            <el-option v-for="item in onShelfCourses" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间" prop="startTime">
          <el-date-picker
            v-model="createForm.startTime"
            type="datetime"
            value-format="YYYY-MM-DDTHH:mm:ss"
            format="YYYY-MM-DD HH:mm"
            placeholder="请选择开课时间"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="教练">
          <el-select
            v-model="createForm.coachId"
            clearable
            filterable
            placeholder="不选取课程默认教练"
            style="width: 100%"
          >
            <el-option v-for="item in onJobCoaches" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="名额">
          <el-input-number
            v-model="createForm.capacity"
            :min="1"
            :max="200"
            placeholder="不填取课程默认容量"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="上课地点">
          <el-input v-model="createForm.room" maxlength="64" placeholder="如团课教室、私教区" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="createForm.remark" type="textarea" :rows="2" maxlength="255" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitCreate">保存</el-button>
      </template>
    </el-dialog>

    <!-- 批量生成一周排期 -->
    <el-dialog v-model="batchVisible" title="批量生成一周排期" width="600px" destroy-on-close>
      <el-form ref="batchFormRef" :model="batchForm" :rules="batchRules" label-width="96px">
        <el-form-item label="课程" prop="courseId">
          <el-select v-model="batchForm.courseId" filterable placeholder="请选择上架课程" style="width: 100%">
            <el-option v-for="item in onShelfCourses" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="起始日期" prop="startDate">
          <el-date-picker
            v-model="batchForm.startDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择一周的起始日期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="排课星期" prop="daysOfWeek">
          <el-checkbox-group v-model="batchForm.daysOfWeek">
            <el-checkbox v-for="item in weekOptions" :key="item.value" :value="item.value">
              {{ item.label }}
            </el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="开课时间" prop="startTimes">
          <div class="time-list">
            <div v-for="(_, index) in batchForm.startTimes" :key="index" class="time-row">
              <el-time-select
                v-model="batchForm.startTimes[index]"
                start="06:00"
                step="00:30"
                end="22:00"
                placeholder="选择时间"
                style="width: 180px"
              />
              <el-button
                type="danger"
                link
                :disabled="batchForm.startTimes.length <= 1"
                @click="removeTime(index)"
              >
                删除
              </el-button>
            </div>
            <el-button link type="primary" @click="addTime">+ 添加时间点</el-button>
          </div>
        </el-form-item>
        <el-form-item label="教练">
          <el-select
            v-model="batchForm.coachId"
            clearable
            filterable
            placeholder="不选取课程默认教练"
            style="width: 100%"
          >
            <el-option v-for="item in onJobCoaches" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="名额">
          <el-input-number
            v-model="batchForm.capacity"
            :min="1"
            :max="200"
            placeholder="不填取课程默认容量"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="上课地点">
          <el-input v-model="batchForm.room" maxlength="64" placeholder="如团课教室、私教区" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="batchVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitBatch">生成排期</el-button>
      </template>
    </el-dialog>

    <!-- 批量生成结果 -->
    <el-dialog v-model="resultVisible" title="批量生成结果" width="500px">
      <el-alert
        :title="`成功生成 ${result?.createdCount ?? 0} 条，跳过 ${result?.skippedCount ?? 0} 条`"
        :type="(result?.skippedCount ?? 0) > 0 ? 'warning' : 'success'"
        :closable="false"
        show-icon
      />
      <ul v-if="result?.skipReasons?.length" class="skip-reasons">
        <li v-for="(reason, index) in result.skipReasons" :key="index">{{ reason }}</li>
      </ul>
      <template #footer>
        <el-button type="primary" @click="resultVisible = false">知道了</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { batchCreateSchedules, cancelSchedule, createSchedule, pageSchedules } from '@/api/schedule'
import { pageCourses } from '@/api/course'
import { pageCoaches } from '@/api/coach'
import type {
  CoachVO,
  CourseVO,
  ScheduleBatchResultVO,
  ScheduleQuery,
  ScheduleVO,
} from '@/api/types'
import { formatDate, formatTimeRange } from '@/utils/format'

const weekOptions = [
  { value: 1, label: '周一' },
  { value: 2, label: '周二' },
  { value: 3, label: '周三' },
  { value: 4, label: '周四' },
  { value: 5, label: '周五' },
  { value: 6, label: '周六' },
  { value: 7, label: '周日' },
]

const loading = ref(false)
const records = ref<ScheduleVO[]>([])
const total = ref(0)
const courses = ref<CourseVO[]>([])
const coaches = ref<CoachVO[]>([])

const onShelfCourses = computed(() => courses.value.filter((item) => item.status === 0))
const onJobCoaches = computed(() => coaches.value.filter((item) => item.status === 0))

const query = reactive<ScheduleQuery>({
  page: 1,
  pageSize: 10,
  date: '',
  courseId: undefined,
  coachId: undefined,
  status: undefined,
})

const loadOptions = async () => {
  try {
    const [courseRes, coachRes] = await Promise.all([
      pageCourses({ page: 1, pageSize: 100 }),
      pageCoaches({ page: 1, pageSize: 100 }),
    ])
    courses.value = courseRes.records
    coaches.value = coachRes.records
  } catch {
    // request 层已统一提示
  }
}

const loadList = async () => {
  loading.value = true
  try {
    const data = await pageSchedules(query)
    records.value = data.records
    total.value = data.total
  } catch {
    // request 层已统一提示
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  query.page = 1
  loadList()
}

const handleReset = () => {
  query.date = ''
  query.courseId = undefined
  query.coachId = undefined
  query.status = undefined
  query.page = 1
  loadList()
}

const handleSizeChange = () => {
  query.page = 1
  loadList()
}

// ---------- 新增单条排期 ----------

const createVisible = ref(false)
const submitting = ref(false)
const createFormRef = ref<FormInstance>()

const createForm = reactive({
  courseId: null as number | null,
  startTime: '',
  coachId: null as number | null,
  capacity: null as number | null,
  room: '',
  remark: '',
})

const createRules: FormRules = {
  courseId: [{ required: true, message: '请选择课程', trigger: 'change' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
}

const openCreate = () => {
  createForm.courseId = null
  createForm.startTime = ''
  createForm.coachId = null
  createForm.capacity = null
  createForm.room = ''
  createForm.remark = ''
  createVisible.value = true
}

const submitCreate = async () => {
  if (!createFormRef.value) {
    return
  }
  const valid = await createFormRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    await createSchedule({
      courseId: createForm.courseId ?? undefined,
      startTime: createForm.startTime,
      coachId: createForm.coachId ?? undefined,
      capacity: createForm.capacity ?? undefined,
      room: createForm.room.trim() || undefined,
      remark: createForm.remark.trim() || undefined,
    })
    ElMessage.success('排期创建成功')
    createVisible.value = false
    await loadList()
  } catch {
    // request 层已统一提示
  } finally {
    submitting.value = false
  }
}

// ---------- 批量生成 ----------

const batchVisible = ref(false)
const batchFormRef = ref<FormInstance>()

const batchForm = reactive({
  courseId: null as number | null,
  startDate: '',
  daysOfWeek: [1, 2, 3, 4, 5, 6, 7] as number[],
  startTimes: ['10:00', '19:00'] as string[],
  coachId: null as number | null,
  capacity: null as number | null,
  room: '',
})

const batchRules: FormRules = {
  courseId: [{ required: true, message: '请选择课程', trigger: 'change' }],
  startDate: [{ required: true, message: '请选择起始日期', trigger: 'change' }],
  daysOfWeek: [
    {
      validator: (_rule, value, callback) => {
        if (!Array.isArray(value) || value.length === 0) {
          callback(new Error('至少选择一个星期'))
          return
        }
        callback()
      },
      trigger: 'change',
    },
  ],
  startTimes: [
    {
      validator: (_rule, value, callback) => {
        const validTimes = Array.isArray(value) ? value.filter((item: string) => !!item) : []
        if (validTimes.length === 0) {
          callback(new Error('至少需要一个开课时间点'))
          return
        }
        callback()
      },
      trigger: 'change',
    },
  ],
}

const openBatch = () => {
  batchForm.courseId = null
  batchForm.startDate = ''
  batchForm.daysOfWeek = [1, 2, 3, 4, 5, 6, 7]
  batchForm.startTimes = ['10:00', '19:00']
  batchForm.coachId = null
  batchForm.capacity = null
  batchForm.room = ''
  batchVisible.value = true
}

const addTime = () => {
  batchForm.startTimes.push('')
}

const removeTime = (index: number) => {
  if (batchForm.startTimes.length <= 1) {
    return
  }
  batchForm.startTimes.splice(index, 1)
}

const resultVisible = ref(false)
const result = ref<ScheduleBatchResultVO | null>(null)

const submitBatch = async () => {
  if (!batchFormRef.value) {
    return
  }
  const valid = await batchFormRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  const startTimes = batchForm.startTimes.filter((item) => !!item)
  submitting.value = true
  try {
    const data = await batchCreateSchedules({
      courseId: batchForm.courseId ?? undefined,
      startDate: batchForm.startDate,
      daysOfWeek: batchForm.daysOfWeek,
      startTimes,
      coachId: batchForm.coachId ?? undefined,
      capacity: batchForm.capacity ?? undefined,
      room: batchForm.room.trim() || undefined,
    })
    batchVisible.value = false
    result.value = data
    resultVisible.value = true
    await loadList()
  } catch {
    // request 层已统一提示
  } finally {
    submitting.value = false
  }
}

// ---------- 取消排期 ----------

const handleCancel = async (row: ScheduleVO) => {
  try {
    await ElMessageBox.confirm(
      `确认取消 ${formatDate(row.startTime)} ${formatTimeRange(row.startTime, row.endTime)} 的「${row.courseName}」排期？`,
      '取消排期',
      { type: 'warning', confirmButtonText: '确认取消', cancelButtonText: '返回' },
    )
  } catch {
    return
  }
  try {
    await cancelSchedule(row.scheduleId)
    ElMessage.success('排期已取消')
    await loadList()
  } catch {
    // request 层已统一提示
  }
}

onMounted(() => {
  loadOptions()
  loadList()
})
</script>

<style scoped>
.time-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
}

.time-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.skip-reasons {
  margin: 14px 0 0;
  padding-left: 20px;
  color: #6b7280;
  font-size: 13px;
  line-height: 1.8;
  max-height: 220px;
  overflow-y: auto;
}
</style>
