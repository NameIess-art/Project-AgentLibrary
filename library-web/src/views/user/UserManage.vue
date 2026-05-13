<template>
  <div class="user-manage">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>👥 用户权限管理</span>
          <div>
            <el-tag type="danger" effect="dark" style="margin-right: 15px">系统管理员专用</el-tag>
            <el-button type="primary" @click="handleAddAdmin">新增管理员</el-button>
          </div>
        </div>
      </template>

      <!-- 搜索栏 -->
      <div style="margin-bottom: 20px;">
        <el-input
            v-model="searchKeyword"
            placeholder="搜索姓名或ID"
            style="width: 200px; margin-right: 10px;"
            clearable
        />
        <el-button type="primary" @click="loadUsers">刷新</el-button>
      </div>

      <el-table :data="filteredList" stripe border style="width: 100%" v-loading="loading" height="500">
        <el-table-column prop="rdId" label="ID" width="80" align="center" sortable />
        <el-table-column prop="rdName" label="姓名" width="120" />
        <el-table-column prop="rdDept" label="单位" width="150" show-overflow-tooltip />

        <el-table-column label="当前身份" width="120" align="center">
          <template #default="scope">
            <el-tag :type="getRoleTagType(scope.row.rdAdminRoles)">
              {{ getRoleName(scope.row) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="权限详情 (实时生效)" min-width="500">
          <template #default="scope">
            <el-checkbox-group
                v-model="scope.row.rolesArr"
                @change="(val) => handleRoleChange(scope.row, val)"
                :disabled="scope.row.rdId === currentUserId"
            >
              <el-checkbox :label="1">借书证管理</el-checkbox>
              <el-checkbox :label="2">图书管理</el-checkbox>
              <el-checkbox :label="4">借阅管理</el-checkbox>
              <el-checkbox :label="8">系统管理</el-checkbox>
              <!-- 新增功能权限位 -->
              <el-checkbox :label="16">读者预约</el-checkbox>
              <el-checkbox :label="32">统计与报表</el-checkbox>
              <el-checkbox :label="64">数据备份</el-checkbox>
            </el-checkbox-group>
          </template>
        </el-table-column>

        <el-table-column prop="rdAdminRoles" label="权限值" width="80" align="center" />
      </el-table>

      <!-- 分页组件 -->
      <div class="pagination-container">
        <el-pagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next, jumper"
            :total="total"
            @size-change="handleSizeChange"
            @current-change="handleCurrentChange"
            background
        />
      </div>
    </el-card>

    <!-- 新增管理员弹窗 -->
    <el-dialog v-model="dialogVisible" title="新增管理员账号" width="550px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="姓名">
          <el-input v-model="form.rdName" placeholder="例如：李管理员" />
        </el-form-item>
        <el-form-item label="性别">
          <el-radio-group v-model="form.rdSex">
            <el-radio label="男">男</el-radio>
            <el-radio label="女">女</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="单位">
          <el-input v-model="form.rdDept" placeholder="例如：图书馆" />
        </el-form-item>
        <el-form-item label="电话">
          <el-input v-model="form.rdPhone" placeholder="联系电话" />
        </el-form-item>

        <!-- 改为选择角色 -->
        <el-form-item label="选择角色">
          <el-select v-model="selectedRoleTemplate" placeholder="请选择角色模板" @change="applyRoleTemplate" style="width: 100%;">
            <el-option label="借书证管理员 (读者管理、预约、统计)" value="card_admin" />
            <el-option label="图书管理员 (图书管理、预约、统计)" value="book_admin" />
            <el-option label="借阅管理员 (借阅管理、预约、统计)" value="borrow_admin" />
            <el-option label="系统管理员 (全权管理)" value="system_admin" />
            <el-option label="自定义 (手动勾选)" value="custom" />
          </el-select>
        </el-form-item>

        <el-form-item label="权限预览">
          <el-checkbox-group v-model="form.rolesArr" :disabled="selectedRoleTemplate !== 'custom'">
            <el-checkbox :label="1">借书证管理</el-checkbox>
            <el-checkbox :label="2">图书管理</el-checkbox>
            <el-checkbox :label="4">借阅管理</el-checkbox>
            <el-checkbox :label="8">系统管理</el-checkbox>
            <el-checkbox :label="16">读者预约</el-checkbox>
            <el-checkbox :label="32">统计与报表</el-checkbox>
            <el-checkbox :label="64">数据备份</el-checkbox>
          </el-checkbox-group>
        </el-form-item>

        <div style="margin-left: 100px; color: #999; font-size: 12px;">
          * 默认密码为 123456，读者类别默认为“教师”(10)
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitAddAdmin">确定创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, reactive, onMounted } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const userList = ref([])
const typeList = ref([]) // 存储读者类别
const currentUserId = ref(0)
const searchKeyword = ref('')
const dialogVisible = ref(false)
const selectedRoleTemplate = ref('')

// 分页状态
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

// 新增管理员表单
const form = reactive({
  rdName: '',
  rdSex: '男',
  rdDept: '图书馆',
  rdPhone: '',
  rolesArr: []
})

// 角色权限映射表
const roleTemplates = {
  'card_admin': [1, 16, 32],
  'book_admin': [2, 16, 32],
  'borrow_admin': [4, 16, 32],
  'system_admin': [1, 2, 4, 8, 16, 32, 64],
  'custom': []
}

const applyRoleTemplate = (val) => {
  if (val && val !== 'custom') {
    form.rolesArr = [...roleTemplates[val]]
  } else if (val === 'custom') {
    form.rolesArr = []
  }
}

const loadCurrentUser = () => {
  const userStr = localStorage.getItem('user')
  if (userStr) {
    currentUserId.value = JSON.parse(userStr).rdId
  }
}

// 获取读者类别列表
const fetchTypes = async () => {
  try {
    const res = await axios.get('http://localhost:8080/reader/types')
    if (res.data.code === 200) {
      typeList.value = res.data.data
    }
  } catch (e) {}
}

const loadUsers = async () => {
  loading.value = true
  try {
    const res = await axios.get('http://localhost:8080/reader/admins', {
      params: { pageNum: currentPage.value, pageSize: pageSize.value }
    })
    if (res.data.code === 200) {
      userList.value = res.data.data.list.map(item => {
        const roles = []
        const val = item.rdAdminRoles || 0
        if ((val & 1) > 0) roles.push(1)
        if ((val & 2) > 0) roles.push(2)
        if ((val & 4) > 0) roles.push(4)
        if ((val & 8) > 0) roles.push(8)
        if ((val & 16) > 0) roles.push(16)
        if ((val & 32) > 0) roles.push(32)
        if ((val & 64) > 0) roles.push(64)
        item.rolesArr = roles
        return item
      })
      total.value = res.data.data.total
    } else {
      ElMessage.error(res.data.msg)
    }
  } catch (e) {
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

// ★★★ 修改：获取身份显示名称 ★★★
const getRoleName = (row) => {
  const roles = row.rdAdminRoles
  // 如果是管理员，显示具体管理角色
  if (roles && roles > 0) {
    // 借书证管理(1) + 读者预约(16) + 统计与报表(32) = 49
    if (roles === 49) return '借书证管理员'
    // 图书管理(2) + 读者预约(16) + 统计与报表(32) = 50
    if (roles === 50) return '图书管理员'
    // 借阅管理(4) + 读者预约(16) + 统计与报表(32) = 52
    if (roles === 52) return '借阅管理员'

    // 如果不符合上述任何特定身份，则显示系统管理员
    return '系统管理员'
  }
  // 如果是普通用户，显示读者类别名称
  if (typeList.value.length > 0) {
    const type = typeList.value.find(t => t.rdType === row.rdType)
    if (type) return type.rdTypeName
  }
  return '普通读者'
}

const getRoleTagType = (roles) => {
  if (!roles || roles === 0) return 'info'
  if ((roles & 8) > 0) return 'danger'
  return 'warning'
}

const handleSizeChange = (val) => { pageSize.value = val; loadUsers(); }
const handleCurrentChange = (val) => { currentPage.value = val; loadUsers(); }

const filteredList = computed(() => {
  if (!searchKeyword.value) return userList.value
  const key = searchKeyword.value.toLowerCase()
  return userList.value.filter(u =>
      String(u.rdId).includes(key) ||
      u.rdName.toLowerCase().includes(key)
  )
})

const handleRoleChange = async (row, newVal) => {
  let newRoleVal = 0
  newVal.forEach(v => newRoleVal += v)

  try {
    const res = await axios.post('http://localhost:8080/reader/setRoles', {
      operatorId: currentUserId.value,
      rdId: row.rdId,
      roles: newRoleVal
    })
    if (res.data.code === 200) {
      ElMessage.success(`用户【${row.rdName}】权限已更新`)
      row.rdAdminRoles = newRoleVal
    } else {
      ElMessage.error(res.data.msg)
      loadUsers()
    }
  } catch (e) {
    ElMessage.error('更新请求失败')
    loadUsers()
  }
}

// 打开新增窗口
const handleAddAdmin = () => {
  Object.assign(form, { rdName: '', rdSex: '男', rdDept: '图书馆', rdPhone: '', rolesArr: [] })
  selectedRoleTemplate.value = ''
  dialogVisible.value = true
}

// 提交新增管理员
const submitAddAdmin = async () => {
  if (!form.rdName) return ElMessage.warning('请输入姓名')
  if (form.rolesArr.length === 0) return ElMessage.warning('请至少选择一个角色或配置权限')

  let roles = 0
  form.rolesArr.forEach(v => roles += v)

  try {
    const addRes = await axios.post('http://localhost:8080/reader/add', {
      rdName: form.rdName,
      rdSex: form.rdSex,
      rdDept: form.rdDept,
      rdPhone: form.rdPhone,
      rdType: 10,
      rdAdminRoles: roles
    })

    if (addRes.data.code === 200) {
      ElMessage.success('管理员账号创建成功！')
      dialogVisible.value = false
      loadUsers()
    } else {
      ElMessage.error(addRes.data.msg)
    }
  } catch (e) {
    ElMessage.error('创建失败')
  }
}

onMounted(() => {
  loadCurrentUser()
  fetchTypes() // 加载读者类型字典
  loadUsers()
})
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.pagination-container { margin-top: 20px; display: flex; justify-content: flex-end; }
</style>