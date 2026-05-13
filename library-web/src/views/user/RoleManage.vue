<template>
  <div class="role-manage">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>🛡️ 角色权限定义</span>
          <el-button type="primary" @click="handleAdd">新增角色</el-button>
        </div>
      </template>

      <el-table :data="roleList" stripe border style="width: 100%" v-loading="loading">
        <el-table-column prop="roleId" label="ID" width="80" align="center" />
        <el-table-column prop="roleName" label="角色名称" width="150" font-weight="bold" />

        <el-table-column label="拥有权限" min-width="300">
          <template #default="scope">
            <el-tag v-if="(scope.row.rolePower & 1) > 0" type="success" style="margin-right:5px">借书证管理</el-tag>
            <el-tag v-if="(scope.row.rolePower & 2) > 0" type="warning" style="margin-right:5px">图书管理</el-tag>
            <el-tag v-if="(scope.row.rolePower & 4) > 0" type="primary" style="margin-right:5px">借阅管理</el-tag>
            <el-tag v-if="(scope.row.rolePower & 8) > 0" type="danger" style="margin-right:5px">系统管理</el-tag>
            <el-tag v-if="scope.row.rolePower === 0" type="info">普通读者权限</el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="roleDesc" label="描述" show-overflow-tooltip />

        <el-table-column label="操作" width="180" align="center">
          <template #default="scope">
            <el-button size="small" type="primary" link @click="handleEdit(scope.row)">配置</el-button>
            <el-button size="small" type="danger" link @click="handleDelete(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 编辑/新增弹窗 -->
    <el-dialog v-model="dialogVisible" :title="form.roleId ? '编辑角色' : '新增角色'" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="角色名称">
          <el-input v-model="form.roleName" placeholder="例如：图书流通员" />
        </el-form-item>
        <el-form-item label="权限配置">
          <el-checkbox-group v-model="form.powerList">
            <el-checkbox :label="1">借书证管理 (办证/挂失)</el-checkbox>
            <el-checkbox :label="2">图书管理 (入库/维护)</el-checkbox>
            <el-checkbox :label="4">借阅管理 (借还/续借)</el-checkbox>
            <el-checkbox :label="8">系统管理 (用户/角色)</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="角色描述">
          <el-input v-model="form.roleDesc" type="textarea" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const roleList = ref([])
const dialogVisible = ref(false)

const form = reactive({
  roleId: null,
  roleName: '',
  roleDesc: '',
  rolePower: 0,
  powerList: [] // 暂存选中的权限值 [1, 4]
})

const loadData = async () => {
  loading.value = true
  try {
    const res = await axios.get('http://localhost:8080/role/list')
    if (res.data.code === 200) roleList.value = res.data.data
  } finally { loading.value = false }
}

const handleAdd = () => {
  Object.assign(form, { roleId: null, roleName: '', roleDesc: '', rolePower: 0, powerList: [] })
  dialogVisible.value = true
}

const handleEdit = (row) => {
  // 解析权限值到数组
  const powers = []
  if ((row.rolePower & 1) > 0) powers.push(1)
  if ((row.rolePower & 2) > 0) powers.push(2)
  if ((row.rolePower & 4) > 0) powers.push(4)
  if ((row.rolePower & 8) > 0) powers.push(8)

  Object.assign(form, {
    roleId: row.roleId,
    roleName: row.roleName,
    roleDesc: row.roleDesc,
    powerList: powers
  })
  dialogVisible.value = true
}

const submitForm = async () => {
  if (!form.roleName) return ElMessage.warning('请输入角色名称')

  // 计算权限总和
  let totalPower = 0
  form.powerList.forEach(p => totalPower += p)
  form.rolePower = totalPower

  try {
    const url = form.roleId ? 'http://localhost:8080/role/update' : 'http://localhost:8080/role/add'
    const res = await axios.post(url, form)
    if (res.data.code === 200) {
      ElMessage.success('保存成功')
      dialogVisible.value = false
      loadData()
    } else {
      ElMessage.error(res.data.msg)
    }
  } catch (e) { ElMessage.error('操作失败') }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除角色【${row.roleName}】吗？`, '警告', { type: 'warning' })
    const res = await axios.post('http://localhost:8080/role/delete', { id: row.roleId })
    if (res.data.code === 200) {
      ElMessage.success('删除成功')
      loadData()
    } else { ElMessage.error(res.data.msg) }
  } catch (e) {}
}

onMounted(() => loadData())
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
</style>