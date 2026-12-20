<template>
  <div class="page-card">
    <div class="filter-bar">
      <el-input
        v-model="query.keyword"
        placeholder="卡号 / 手机号 / 昵称"
        clearable
        style="width: 220px"
        @keyup.enter="handleSearch"
      />
      <el-select v-model="query.memberType" placeholder="会员类型" clearable style="width: 140px">
        <el-option v-for="item in memberTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 120px">
        <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
      <div style="margin-left: auto">
        <el-button type="primary" @click="openCreate">新增会员（开卡）</el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="records" empty-text="暂无会员数据">
      <el-table-column label="会员卡号" min-width="150">
        <template #default="{ row }">{{ row.memberNo || '-' }}</template>
      </el-table-column>
      <el-table-column label="昵称" min-width="110">
        <template #default="{ row }">{{ row.nickname || '-' }}</template>
      </el-table-column>
      <el-table-column label="手机号" width="130">
        <template #default="{ row }">{{ row.mobile || '-' }}</template>
      </el-table-column>
      <el-table-column label="会员类型" width="100">
        <template #default="{ row }">
          <el-tag :type="row.memberType > 0 ? 'success' : 'info'" size="small">
            {{ row.memberTypeName }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="会员卡到期日" width="120">
        <template #default="{ row }">{{ formatDate(row.cardExpireDate) }}</template>
      </el-table-column>
      <el-table-column label="剩余天数" width="100">
        <template #default="{ row }">
          {{ row.remainDays != null ? `${row.remainDays} 天` : '-' }}
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)" size="small">{{ row.statusName }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link :disabled="row.status === 3" @click="openRenew(row)">续费</el-button>
          <el-button type="danger" link :disabled="row.status === 3" @click="handleCancel(row)">注销</el-button>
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

    <!-- 新增会员（开卡） -->
    <el-dialog v-model="createVisible" title="新增会员（开卡）" width="520px" destroy-on-close>
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-width="96px">
        <el-form-item label="手机号" prop="mobile">
          <el-input v-model="createForm.mobile" placeholder="请输入 11 位手机号" maxlength="11" />
        </el-form-item>
        <el-form-item label="会员类型" prop="memberType">
          <el-select v-model="createForm.memberType" style="width: 100%">
            <el-option v-for="item in cardTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="生效日">
          <el-date-picker
            v-model="createForm.cardStartDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="不填默认当天"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="到期日">
          <el-date-picker
            v-model="createForm.cardExpireDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="不填按会员类型自动推算"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="createForm.remark" type="textarea" :rows="2" maxlength="255" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="createSubmitting" @click="submitCreate">确认开卡</el-button>
      </template>
    </el-dialog>

    <!-- 会员续费 -->
    <el-dialog v-model="renewVisible" title="会员续费" width="480px" destroy-on-close>
      <div v-if="renewTarget" class="renew-summary">
        <span>会员：{{ renewTarget.nickname || '-' }}（{{ renewTarget.mobile || '-' }}）</span>
        <span>当前到期日：{{ formatDate(renewTarget.cardExpireDate) }}</span>
      </div>
      <el-form label-width="96px">
        <el-form-item label="续费类型">
          <el-select v-model="renewForm.memberType" style="width: 100%">
            <el-option v-for="item in cardTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="renewForm.remark" type="textarea" :rows="2" maxlength="255" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="renewVisible = false">取消</el-button>
        <el-button type="primary" :loading="renewSubmitting" @click="submitRenew">确认续费</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { cancelMember, createMember, pageMembers, renewMember } from '@/api/member'
import type { MemberQuery, MemberVO } from '@/api/types'
import { formatDate } from '@/utils/format'

type TagType = 'success' | 'warning' | 'info' | 'primary' | 'danger'

const memberTypeOptions = [
  { value: 0, label: '非会员' },
  { value: 1, label: '月卡' },
  { value: 2, label: '季卡' },
  { value: 3, label: '年卡' },
]

const cardTypeOptions = memberTypeOptions.filter((item) => item.value > 0)

const statusOptions = [
  { value: 0, label: '正常' },
  { value: 1, label: '冻结' },
  { value: 2, label: '过期' },
  { value: 3, label: '注销' },
]

const statusTagType = (status: number): TagType => {
  if (status === 0) return 'success'
  if (status === 1) return 'warning'
  if (status === 2) return 'info'
  return 'danger'
}

const loading = ref(false)
const records = ref<MemberVO[]>([])
const total = ref(0)

const query = reactive<MemberQuery>({
  page: 1,
  pageSize: 10,
  keyword: '',
  memberType: undefined,
  status: undefined,
})

const loadList = async () => {
  loading.value = true
  try {
    const data = await pageMembers(query)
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
  query.memberType = undefined
  query.status = undefined
  query.page = 1
  loadList()
}

const handleSizeChange = () => {
  query.page = 1
  loadList()
}

// ---------- 新增会员（开卡） ----------

const createVisible = ref(false)
const createSubmitting = ref(false)
const createFormRef = ref<FormInstance>()
const createForm = reactive({
  mobile: '',
  memberType: 1,
  cardStartDate: '',
  cardExpireDate: '',
  remark: '',
})

const createRules: FormRules = {
  mobile: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' },
  ],
  memberType: [{ required: true, message: '请选择会员类型', trigger: 'change' }],
}

const openCreate = () => {
  createForm.mobile = ''
  createForm.memberType = 1
  createForm.cardStartDate = ''
  createForm.cardExpireDate = ''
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
  createSubmitting.value = true
  try {
    await createMember({
      mobile: createForm.mobile.trim(),
      memberType: createForm.memberType,
      cardStartDate: createForm.cardStartDate || undefined,
      cardExpireDate: createForm.cardExpireDate || undefined,
      remark: createForm.remark.trim() || undefined,
    })
    ElMessage.success('开卡成功')
    createVisible.value = false
    await loadList()
  } catch {
    // request 层已统一提示
  } finally {
    createSubmitting.value = false
  }
}

// ---------- 续费 ----------

const renewVisible = ref(false)
const renewSubmitting = ref(false)
const renewTarget = ref<MemberVO | null>(null)
const renewForm = reactive({
  memberType: 1,
  remark: '',
})

const openRenew = (row: MemberVO) => {
  renewTarget.value = row
  renewForm.memberType = row.memberType > 0 ? row.memberType : 1
  renewForm.remark = ''
  renewVisible.value = true
}

const submitRenew = async () => {
  if (!renewTarget.value) {
    return
  }
  renewSubmitting.value = true
  try {
    await renewMember(renewTarget.value.id, {
      memberType: renewForm.memberType,
      remark: renewForm.remark.trim() || undefined,
    })
    ElMessage.success('续费成功')
    renewVisible.value = false
    await loadList()
  } catch {
    // request 层已统一提示
  } finally {
    renewSubmitting.value = false
  }
}

// ---------- 注销 ----------

const handleCancel = async (row: MemberVO) => {
  if (!row.mobile) {
    ElMessage.warning('该会员没有手机号，无法注销')
    return
  }
  try {
    await ElMessageBox.confirm(
      `确认注销会员「${row.nickname || row.mobile}」？注销后数据保留，但该会员无法再预约。`,
      '注销会员',
      { type: 'warning', confirmButtonText: '确认注销', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  try {
    await cancelMember(row.mobile)
    ElMessage.success('已注销')
    await loadList()
  } catch {
    // request 层已统一提示
  }
}

onMounted(loadList)
</script>

<style scoped>
.renew-summary {
  display: flex;
  flex-direction: column;
  gap: 4px;
  background: #f9fafb;
  border-radius: 6px;
  padding: 10px 12px;
  margin-bottom: 16px;
  color: #4b5563;
  font-size: 13px;
}
</style>
