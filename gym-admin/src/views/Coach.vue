<template>
  <div class="page-card">
    <div class="filter-bar">
      <el-input
        v-model="query.keyword"
        placeholder="姓名 / 手机号 / 擅长方向"
        clearable
        style="width: 240px"
        @keyup.enter="handleSearch"
      />
      <el-select v-model="query.status" placeholder="在职状态" clearable style="width: 130px">
        <el-option label="在职" :value="0" />
        <el-option label="离职" :value="1" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
      <div style="margin-left: auto">
        <el-button type="primary" @click="openCreate">新增教练</el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="records" empty-text="暂无教练数据">
      <el-table-column prop="name" label="姓名" width="110" />
      <el-table-column label="性别" width="70">
        <template #default="{ row }">{{ genderText(row.gender) }}</template>
      </el-table-column>
      <el-table-column label="手机号" width="130">
        <template #default="{ row }">{{ row.mobile || '-' }}</template>
      </el-table-column>
      <el-table-column label="头衔" min-width="120">
        <template #default="{ row }">{{ row.title || '-' }}</template>
      </el-table-column>
      <el-table-column label="擅长方向" min-width="160" show-overflow-tooltip>
        <template #default="{ row }">{{ row.specialty || '-' }}</template>
      </el-table-column>
      <el-table-column label="从业年限" width="90">
        <template #default="{ row }">{{ row.teachYears }} 年</template>
      </el-table-column>
      <el-table-column prop="sort" label="排序" width="70" />
      <el-table-column label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status === 0 ? 'success' : 'info'" size="small">{{ row.statusName }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="130" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="openEdit(row)">编辑</el-button>
          <el-button type="danger" link :disabled="row.status !== 0" @click="handleResign(row)">
            离职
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
      :title="editingId === null ? '新增教练' : '编辑教练'"
      width="640px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="姓名" prop="name">
              <el-input v-model="form.name" maxlength="32" placeholder="请输入教练姓名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="性别">
              <el-radio-group v-model="form.gender">
                <el-radio :value="1">男</el-radio>
                <el-radio :value="2">女</el-radio>
                <el-radio :value="0">未知</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="手机号" prop="mobile">
              <el-input v-model="form.mobile" maxlength="11" placeholder="选填" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="头衔" prop="title">
              <el-input v-model="form.title" maxlength="64" placeholder="如高级私教、团课教练" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="擅长方向" prop="specialty">
          <el-input v-model="form.specialty" maxlength="255" placeholder="如增肌减脂、体态矫正" />
        </el-form-item>
        <el-form-item label="个人简介" prop="intro">
          <el-input v-model="form.intro" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="从业年限">
              <el-input-number v-model="form.teachYears" :min="0" :max="255" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="展示排序">
              <el-input-number v-model="form.sort" :min="0" :max="9999" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item v-if="editingId !== null" label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="0">在职</el-radio>
            <el-radio :value="1">离职</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="255" show-word-limit />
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
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { createCoach, pageCoaches, resignCoach, updateCoach } from '@/api/coach'
import type { CoachQuery, CoachVO } from '@/api/types'
import { genderText } from '@/utils/format'

const loading = ref(false)
const records = ref<CoachVO[]>([])
const total = ref(0)

const query = reactive<CoachQuery>({
  page: 1,
  pageSize: 10,
  keyword: '',
  status: undefined,
})

const loadList = async () => {
  loading.value = true
  try {
    const data = await pageCoaches(query)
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
  gender: 1,
  mobile: '',
  title: '',
  specialty: '',
  intro: '',
  teachYears: 0,
  sort: 0,
  remark: '',
  status: 0,
})

const rules: FormRules = {
  name: [
    { required: true, message: '请输入教练姓名', trigger: 'blur' },
    { max: 32, message: '教练姓名不能超过32个字符', trigger: 'blur' },
  ],
  mobile: [{ pattern: /^$|^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }],
  title: [{ max: 64, message: '头衔不能超过64个字符', trigger: 'blur' }],
  specialty: [{ max: 255, message: '擅长方向不能超过255个字符', trigger: 'blur' }],
  intro: [{ max: 500, message: '个人简介不能超过500个字符', trigger: 'blur' }],
  remark: [{ max: 255, message: '备注不能超过255个字符', trigger: 'blur' }],
}

const openCreate = () => {
  editingId.value = null
  form.name = ''
  form.gender = 1
  form.mobile = ''
  form.title = ''
  form.specialty = ''
  form.intro = ''
  form.teachYears = 0
  form.sort = 0
  form.remark = ''
  form.status = 0
  dialogVisible.value = true
}

const openEdit = (row: CoachVO) => {
  editingId.value = row.id
  form.name = row.name
  form.gender = row.gender
  form.mobile = row.mobile || ''
  form.title = row.title || ''
  form.specialty = row.specialty || ''
  form.intro = row.intro || ''
  form.teachYears = row.teachYears ?? 0
  form.sort = row.sort ?? 0
  form.remark = row.remark || ''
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
      gender: form.gender,
      mobile: form.mobile.trim(),
      title: form.title.trim(),
      specialty: form.specialty.trim(),
      intro: form.intro.trim(),
      teachYears: form.teachYears,
      sort: form.sort,
      remark: form.remark.trim(),
    }
    if (editingId.value === null) {
      await createCoach(payload)
      ElMessage.success('新增成功')
    } else {
      await updateCoach(editingId.value, { ...payload, status: form.status })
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

// ---------- 离职 ----------

const handleResign = async (row: CoachVO) => {
  try {
    await ElMessageBox.confirm(
      `确认将教练「${row.name}」标记为离职？离职后不能再被课程和排期绑定，历史数据保留。`,
      '教练离职',
      { type: 'warning', confirmButtonText: '确认离职', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  try {
    await resignCoach(row.id)
    ElMessage.success('已标记离职')
    await loadList()
  } catch {
    // request 层已统一提示
  }
}

onMounted(loadList)
</script>
