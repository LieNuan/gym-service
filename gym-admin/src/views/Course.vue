<template>
  <div class="page-card">
    <div class="filter-bar">
      <el-input
        v-model="query.keyword"
        placeholder="课程名称 / 介绍"
        clearable
        style="width: 200px"
        @keyup.enter="handleSearch"
      />
      <el-select v-model="query.type" placeholder="课程类型" clearable style="width: 120px">
        <el-option label="团课" :value="1" />
        <el-option label="私教" :value="2" />
      </el-select>
      <el-select v-model="query.level" placeholder="难度" clearable style="width: 110px">
        <el-option v-for="item in levelOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="query.coachId" placeholder="教练" clearable filterable style="width: 130px">
        <el-option v-for="item in coaches" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 110px">
        <el-option label="上架" :value="0" />
        <el-option label="下架" :value="1" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
      <div style="margin-left: auto">
        <el-button type="primary" @click="openCreate">新增课程</el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="records" empty-text="暂无课程数据">
      <el-table-column prop="name" label="课程名称" min-width="150" show-overflow-tooltip />
      <el-table-column label="类型" width="80">
        <template #default="{ row }">
          <el-tag :type="row.type === 2 ? 'warning' : 'success'" size="small">{{ row.typeName }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="默认教练" width="110">
        <template #default="{ row }">{{ row.coachName || '-' }}</template>
      </el-table-column>
      <el-table-column label="时长" width="90">
        <template #default="{ row }">{{ row.duration }} 分钟</template>
      </el-table-column>
      <el-table-column prop="capacity" label="容量" width="70" />
      <el-table-column label="价格" width="90">
        <template #default="{ row }">¥{{ Number(row.price).toFixed(2) }}</template>
      </el-table-column>
      <el-table-column prop="levelName" label="难度" width="80" />
      <el-table-column label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status === 0 ? 'success' : 'info'" size="small">{{ row.statusName }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="sort" label="排序" width="70" />
      <el-table-column label="操作" width="130" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="openEdit(row)">编辑</el-button>
          <el-button type="danger" link :disabled="row.status !== 0" @click="handleOffShelf(row)">
            下架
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

    <el-dialog
      v-model="dialogVisible"
      :title="editingId === null ? '新增课程' : '编辑课程'"
      width="640px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="课程名称" prop="name">
          <el-input v-model="form.name" maxlength="64" placeholder="请输入课程名称" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="课程类型" prop="type">
              <el-radio-group v-model="form.type">
                <el-radio :value="1">团课</el-radio>
                <el-radio :value="2">私教</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="默认教练" prop="coachId">
              <el-select v-model="form.coachId" clearable filterable placeholder="私教必选" style="width: 100%">
                <el-option
                  v-for="item in formCoachOptions"
                  :key="item.id"
                  :label="item.status === 0 ? item.name : `${item.name}（离职）`"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="时长(分钟)">
              <el-input-number v-model="form.duration" :min="10" :max="300" :step="5" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="容量">
              <el-input-number v-model="form.capacity" :min="1" :max="200" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="价格(元)">
              <el-input-number
                v-model="form.price"
                :min="0"
                :max="99999999"
                :precision="2"
                :step="10"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="难度">
              <el-select v-model="form.level" style="width: 100%">
                <el-option v-for="item in levelOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="展示排序">
              <el-input-number v-model="form.sort" :min="0" :max="9999" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="课程介绍">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item v-if="editingId !== null" label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="0">上架</el-radio>
            <el-radio :value="1">下架</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { createCourse, offShelfCourse, pageCourses, updateCourse } from '@/api/course'
import { pageCoaches } from '@/api/coach'
import type { CoachVO, CourseQuery, CourseVO } from '@/api/types'

const levelOptions = [
  { value: 0, label: '不限' },
  { value: 1, label: '初级' },
  { value: 2, label: '中级' },
  { value: 3, label: '高级' },
]

const loading = ref(false)
const records = ref<CourseVO[]>([])
const total = ref(0)
const coaches = ref<CoachVO[]>([])

const query = reactive<CourseQuery>({
  page: 1,
  pageSize: 10,
  keyword: '',
  type: undefined,
  level: undefined,
  coachId: undefined,
  status: undefined,
})

const loadCoaches = async () => {
  try {
    const data = await pageCoaches({ page: 1, pageSize: 100 })
    coaches.value = data.records
  } catch {
    // request 层已统一提示
  }
}

const loadList = async () => {
  loading.value = true
  try {
    const data = await pageCourses(query)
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
  query.keyword = ''
  query.type = undefined
  query.level = undefined
  query.coachId = undefined
  query.status = undefined
  query.page = 1
  loadList()
}

const handleSizeChange = () => {
  query.page = 1
  loadList()
}

// ---------- 新增 / 编辑 ----------

const dialogVisible = ref(false)
const submitting = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()

const form = reactive({
  name: '',
  type: 1,
  coachId: null as number | null,
  duration: 60,
  capacity: 10,
  price: 0,
  level: 0,
  description: '',
  sort: 0,
  status: 0,
})

// 表单里只显示在职教练，编辑历史课程时保留当前已绑定的离职教练
const formCoachOptions = computed(() =>
  coaches.value.filter((item) => item.status === 0 || item.id === form.coachId),
)

const rules: FormRules = {
  name: [
    { required: true, message: '请输入课程名称', trigger: 'blur' },
    { max: 64, message: '课程名称不能超过64个字符', trigger: 'blur' },
  ],
  type: [{ required: true, message: '请选择课程类型', trigger: 'change' }],
  coachId: [
    {
      validator: (_rule, value, callback) => {
        if (form.type === 2 && (value === null || value === undefined || value === '')) {
          callback(new Error('私教课程必须绑定教练'))
          return
        }
        callback()
      },
      trigger: 'change',
    },
  ],
}

const openCreate = () => {
  editingId.value = null
  form.name = ''
  form.type = 1
  form.coachId = null
  form.duration = 60
  form.capacity = 10
  form.price = 0
  form.level = 0
  form.description = ''
  form.sort = 0
  form.status = 0
  dialogVisible.value = true
}

const openEdit = (row: CourseVO) => {
  editingId.value = row.id
  form.name = row.name
  form.type = row.type
  form.coachId = row.coachId
  form.duration = row.duration
  form.capacity = row.capacity
  form.price = Number(row.price)
  form.level = row.level
  form.description = row.description || ''
  form.sort = row.sort ?? 0
  form.status = row.status
  dialogVisible.value = true
}

const handleSubmit = async () => {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    const payload = {
      name: form.name.trim(),
      type: form.type,
      coachId: form.coachId ?? null,
      duration: form.duration,
      capacity: form.capacity,
      price: form.price,
      level: form.level,
      description: form.description.trim(),
      sort: form.sort,
    }
    if (editingId.value === null) {
      await createCourse(payload)
      ElMessage.success('新增成功')
    } else {
      await updateCourse(editingId.value, { ...payload, status: form.status })
      ElMessage.success('修改成功')
    }
    dialogVisible.value = false
    await loadList()
  } catch {
    // request 层已统一提示
  } finally {
    submitting.value = false
  }
}

// ---------- 下架 ----------

const handleOffShelf = async (row: CourseVO) => {
  try {
    await ElMessageBox.confirm(
      `确认下架课程「${row.name}」？下架后不能再生成排期，已有排期不受影响。`,
      '下架课程',
      { type: 'warning', confirmButtonText: '确认下架', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  try {
    await offShelfCourse(row.id)
    ElMessage.success('已下架')
    await loadList()
  } catch {
    // request 层已统一提示
  }
}

onMounted(() => {
  loadCoaches()
  loadList()
})
</script>
