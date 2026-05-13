<template>
  <div class="type-manage">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>🏷️ 读者类型管理</span>
          <el-button type="primary" size="small" @click="handleAdd">新增类型</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe border style="width: 100%" v-loading="loading">
        <el-table-column prop="rdType" label="类型编号" width="100" align="center" sortable />
        <el-table-column prop="rdTypeName" label="类型名称" width="150" />
        <el-table-column prop="canLendQty" label="可借数量" width="100" align="center" />
        <el-table-column prop="canLendDay" label="可借天数" width="100" align="center" />
        <el-table-column prop="canContinueTimes" label="续借次数" width="100" align="center" />
        <el-table-column prop="punishRate" label="罚款率(元/天)" width="120" align="center" />
        <el-table-column prop="dateValid" label="有效期(年)" width="100" align="center">
          <template #default="scope">
            {{ scope.row.dateValid === 0 ? '永久' : scope.row.dateValid }}
          </template>
        </el-table-column>

        <el-table-column label="操作" min-width="150" align="center">
          <template #default="scope">
            <el-button size="small" type="primary" link @click="handleEdit(scope.row)">编辑</el-button>
            <el-button size="small" type="danger" link @click="handleDelete(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 编辑/新增 弹窗 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑类型' : '新增类型'" width="500px">
      <el-form :model="form" label-width="110px">
        <el-form-item label="类型编号(ID)">
          <el-input-number v-model="form.rdType" :disabled="isEdit" placeholder="唯一编号，如 50" />
          <div v-if="!isEdit" style="font-size:12px; color:#999; margin-left: 10px;">(创建后不可修改)</div>
        </el-form-item>
        <el-form-item label="类型名称">
          <el-input v-model="form.rdTypeName" placeholder="如：博士生" />
        </el-form-item>
        <el-form-item label="可借数量">
          <el-input-number v-model="form.canLendQty" :min="0" />
        </el-form-item>
        <el-form-item label="可借天数">
          <el-input-number v-model="form.canLendDay" :min="0" />
        </el-form-item>
        <el-form-item label="可续借次数">
          <el-input-number v-model="form.canContinueTimes" :min="0" />
        </el-form-item>
        <el-form-item label="罚款率">
          <el-input-number v-model="form.punishRate" :precision="2" :step="0.01" :min="0" /> 元/天
        </el-form-item>
        <el-form-item label="有效期(年)">
          <el-input-number v-model="form.dateValid" :min="0" />
          <span style="font-size:12px; color:#999; margin-left: 10px;">(0表示永久)</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const tableData = ref([])
const dialogVisible = ref(false)
const isEdit = ref(false)

const form = reactive({
  rdType: 0,
  rdTypeName: '',
  canLendQty: 5,
  canLendDay: 30,
  canContinueTimes: 1,
  punishRate: 0.05,
  dateValid: 4
})

const loadData = async () => {
  loading.value = true
  try {
    const res = await axios.get('http://localhost:8080/readertype/list')
    if (res.data.code === 200) tableData.value = res.data.data
  } catch (e) { ElMessage.error('加载失败') }
  finally { loading.value = false }
}

const handleAdd = () => {
  isEdit.value = false
  // 重置表单，建议给 ID 一个默认建议值或者空
  Object.assign(form, { rdType: null, rdTypeName: '', canLendQty: 5, canLendDay: 30, canContinueTimes: 1, punishRate: 0.05, dateValid: 4 })
  dialogVisible.value = true
}

const handleEdit = (row) => {
  isEdit.value = true
  Object.assign(form, row)
  dialogVisible.value = true
}

const submitForm = async () => {
  if (!form.rdTypeName || !form.rdType) return ElMessage.warning('请填写编号和名称')

  try {
    const url = isEdit.value ? 'http://localhost:8080/readertype/update' : 'http://localhost:8080/readertype/add'
    const res = await axios.post(url, form)
    if (res.data.code === 200) {
      ElMessage.success('操作成功')
      dialogVisible.value = false
      loadData()
    } else {
      ElMessage.error(res.data.msg)
    }
  } catch (e) { ElMessage.error('请求失败') }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除类型【${row.rdTypeName}】吗？如果已有该类型读者，可能会报错。`, '警告', { type: 'warning' })
    const res = await axios.post('http://localhost:8080/readertype/delete', { id: row.rdType })
    if (res.data.code === 200) {
      ElMessage.success('删除成功')
      loadData()
    } else {
      ElMessage.error(res.data.msg)
    }
  } catch (e) {}
}

onMounted(() => loadData())
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
</style>