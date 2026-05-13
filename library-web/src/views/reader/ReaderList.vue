<template>
  <div class="reader-list">
    <el-card class="search-box">
      <el-form :inline="true" :model="searchForm">
        <el-form-item label="读者查询">
          <el-input v-model="searchForm.name" placeholder="姓名/单位/证号" clearable @clear="handleSearch" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button type="success" @click="handleAdd">办理借书证</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="table-box">
      <el-table :data="readerList" stripe border v-loading="loading" height="600">
        <el-table-column prop="rdId" label="借书证号" width="100" align="center" sortable />
        <el-table-column label="照片" width="80" align="center">
          <template #default="scope">
            <el-avatar v-if="scope.row.rdPhoto" :src="'data:image/jpeg;base64,' + scope.row.rdPhoto" />
            <el-avatar v-else icon="UserFilled" />
          </template>
        </el-table-column>
        <el-table-column prop="rdName" label="姓名" width="100" />
        <el-table-column label="身份" width="120" align="center">
          <template #default="scope">
            <el-tag :type="getIdentityTagType(scope.row)">{{ getIdentityName(scope.row) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="rdDept" label="单位" show-overflow-tooltip />
        <el-table-column prop="rdPhone" label="电话" width="120" />
        <el-table-column prop="rdEmail" label="邮箱" width="150" show-overflow-tooltip />
        <el-table-column prop="rdBorrowQty" label="在借" width="70" align="center">
          <template #default="scope">
            <span :style="scope.row.rdBorrowQty > 0 ? 'color:red;font-weight:bold' : ''">{{ scope.row.rdBorrowQty }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="rdStatus" label="状态" width="80" align="center">
          <template #default="scope">
            <el-tag :type="getStatusType(scope.row.rdStatus)">{{ scope.row.rdStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="250" align="center">
          <template #default="scope">
            <el-button size="small" type="primary" link @click="handleEdit(scope.row)">编辑</el-button>
            <el-button v-if="scope.row.rdStatus === '有效'" size="small" type="warning" link @click="changeStatus(scope.row, '挂失')">挂失</el-button>
            <el-button v-if="scope.row.rdStatus === '挂失'" size="small" type="success" link @click="changeStatus(scope.row, '有效')">解挂</el-button>
            <el-button size="small" link @click="handleReissue(scope.row)">补办</el-button>
            <el-button v-if="scope.row.rdStatus !== '注销'" size="small" type="danger" link @click="changeStatus(scope.row, '注销')">注销</el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <!-- ★★★ 更新分页组件 ★★★ -->
      <div class="pagination-container">
        <el-pagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :page-sizes="[10, 20, 50, 100]"
            layout="total, sizes, prev, pager, next, jumper"
            :total="total"
            @size-change="handleSizeChange"
            @current-change="handleCurrentChange"
            background
        />
      </div>
    </el-card>

    <!-- 办证/编辑 弹窗 -->
    <el-dialog v-model="dialogVisible" :title="form.rdId ? '读者信息变更' : '办理借书证'" width="600px">
      <el-form :model="form" label-width="80px">
        <el-row>
          <el-col :span="16">
            <el-form-item label="姓名"><el-input v-model="form.rdName" /></el-form-item>
            <el-form-item label="性别">
              <el-radio-group v-model="form.rdSex">
                <el-radio label="男">男</el-radio>
                <el-radio label="女">女</el-radio>
              </el-radio-group>
            </el-form-item>
            <!-- ★★★ 新增：密码修改输入框 ★★★ -->
            <el-form-item label="密码">
              <el-input 
                v-model="form.rdPwd" 
                type="password" 
                show-password 
                :placeholder="form.rdId ? '留空则不修改密码' : '留空则默认123'" 
              />
            </el-form-item>
            <el-form-item label="类别">
              <el-select v-model="form.rdType" placeholder="请选择" style="width: 100%">
                <el-option v-for="item in typeList" :key="item.rdType" :label="item.rdTypeName" :value="item.rdType" />
              </el-select>
            </el-form-item>
            <el-form-item label="单位"><el-input v-model="form.rdDept" /></el-form-item>
          </el-col>
          <el-col :span="8" style="padding-left: 20px;">
            <el-form-item label-width="0">
              <el-upload
                class="avatar-uploader"
                action="#"
                :show-file-list="false"
                :auto-upload="false"
                :on-change="handlePhotoChange"
              >
                <img v-if="form.rdPhoto" :src="'data:image/jpeg;base64,' + form.rdPhoto" class="avatar" />
                <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
              </el-upload>
              <div style="text-align: center; font-size: 12px; color: #999;">上传照片</div>
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row>
          <el-col :span="12"><el-form-item label="电话"><el-input v-model="form.rdPhone" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="邮箱"><el-input v-model="form.rdEmail" /></el-form-item></el-col>
        </el-row>
        
        <!-- 管理员赋予权限 (仅系统管理员可见) -->
        <el-form-item label="管理权限" v-if="isSystemAdmin">
           <el-checkbox-group v-model="form.rolesArr">
              <el-checkbox :label="1">借书证</el-checkbox>
              <el-checkbox :label="2">图书</el-checkbox>
              <el-checkbox :label="4">借阅</el-checkbox>
              <el-checkbox :label="8">系统</el-checkbox>
              <el-checkbox :label="16">预约</el-checkbox>
              <el-checkbox :label="32">统计</el-checkbox>
              <el-checkbox :label="64">备份</el-checkbox>
           </el-checkbox-group>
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
import { ref, reactive, onMounted, computed } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, UserFilled } from '@element-plus/icons-vue'

const loading = ref(false)
const dialogVisible = ref(false)
const readerList = ref([])
const typeList = ref([])
const searchForm = reactive({ name: '' })
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const currentUserId = ref(0)
const isSystemAdmin = ref(false)

// ★★★ 修改：增加 rdPwd 字段 ★★★
const form = reactive({ 
  rdId: null, rdName: '', rdSex: '男', rdType: null, 
  rdDept: '', rdPhone: '', rdEmail: '', rdPhoto: '', rdPwd: '', 
  rdAdminRoles: 0, rolesArr: [] 
})

const fetchTypes = async () => {
  try { const res = await axios.get('http://localhost:8080/reader/types'); if (res.data.code===200) typeList.value = res.data.data; } catch (e) {}
}

const fetchReaders = async () => {
  loading.value = true
  try {
    const res = await axios.get('http://localhost:8080/reader/list', {
      params: { name: searchForm.name, pageNum: currentPage.value, pageSize: pageSize.value }
    })
    if (res.data.code === 200) {
      readerList.value = res.data.data.list
      total.value = res.data.data.total
    }
  } catch (e) { ElMessage.error('加载失败') } finally { loading.value = false }
}

const handlePhotoChange = (file) => {
  const reader = new FileReader()
  reader.readAsDataURL(file.raw)
  reader.onload = () => { form.rdPhoto = reader.result.split(',')[1] }
}

const getIdentityName = (row) => {
  const roles = row.rdAdminRoles
  if (roles && roles > 0) {
    if (roles === 49) return '借书证管理员'
    if (roles === 50) return '图书管理员'
    if (roles === 52) return '借阅管理员'
    return '系统管理员'
  }
  if (typeList.value.length > 0) {
    const type = typeList.value.find(t => t.rdType === row.rdType)
    if (type) return type.rdTypeName
  }
  return '普通读者'
}
const getIdentityTagType = (row) => (row.rdAdminRoles > 0 ? 'danger' : 'info')
const getStatusType = (s) => s === '有效' ? 'success' : (s === '注销' ? 'info' : 'warning')

const handleSearch = () => { currentPage.value = 1; fetchReaders(); }

// ★★★ 新增：分页事件处理 ★★★
const handleSizeChange = (val) => {
  pageSize.value = val
  fetchReaders()
}
const handleCurrentChange = (val) => {
  currentPage.value = val
  fetchReaders()
}

const handleAdd = () => {
  Object.assign(form, { rdId: null, rdName: '', rdSex: '男', rdType: null, rdDept: '', rdPhone: '', rdEmail: '', rdPhoto: '', rdPwd: '', rdAdminRoles: 0, rolesArr: [] })
  dialogVisible.value = true
}
const handleEdit = (row) => { 
  Object.assign(form, row)
  // ★★★ 核心修改：编辑时置空密码，避免显示加密串或误修改 ★★★
  form.rdPwd = '' 
  
  // 解析权限
  form.rolesArr = []
  const roles = [1, 2, 4, 8, 16, 32, 64]
  roles.forEach(r => { if((row.rdAdminRoles & r) > 0) form.rolesArr.push(r) })
  dialogVisible.value = true 
}

const submitForm = async () => {
  if (!form.rdName || !form.rdType) return ElMessage.warning('请补全信息')
  
  // 计算权限总和
  let totalRoles = 0
  if (form.rolesArr && form.rolesArr.length > 0) {
      form.rolesArr.forEach(r => totalRoles += r)
  }
  form.rdAdminRoles = totalRoles

  try {
    const url = form.rdId ? 'http://localhost:8080/reader/update' : 'http://localhost:8080/reader/add'
    
    // 如果编辑且密码为空，则删除 rdPwd 字段以防止后端将其更新为空字符串（取决于后端实现，通常这样更安全）
    const payload = { ...form }
    if (form.rdId && !form.rdPwd) {
      delete payload.rdPwd
    }

    const res = await axios.post(url, payload)
    if (res.data.code === 200) {
      ElMessage.success('操作成功')
      dialogVisible.value = false
      fetchReaders()
    } else { ElMessage.error(res.data.msg) }
  } catch (e) { ElMessage.error('操作失败') }
}

const changeStatus = async (row, status) => {
  try {
    await ElMessageBox.confirm(`确定将状态改为${status}？`, '提示', { type: 'warning' })
    await axios.post('http://localhost:8080/reader/changeStatus', { rdId: row.rdId, status })
    ElMessage.success('操作成功'); fetchReaders();
  } catch(e) {}
}

const handleReissue = async (row) => {
  try {
    await ElMessageBox.confirm('确定补办？原证将失效。', '提示')
    const res = await axios.post('http://localhost:8080/reader/reissue', { oldRdId: row.rdId })
    if(res.data.code===200) { ElMessage.success(res.data.data); fetchReaders(); } else { ElMessage.error(res.data.msg); }
  } catch(e) {}
}

onMounted(() => {
  const user = JSON.parse(localStorage.getItem('user'))
  if (user) { 
      currentUserId.value = user.rdId
      isSystemAdmin.value = (user.rdAdminRoles & 8) > 0
  }
  fetchTypes()
  fetchReaders()
})
</script>

<style scoped>
.avatar-uploader .el-upload { border: 1px dashed #d9d9d9; border-radius: 6px; cursor: pointer; position: relative; overflow: hidden; }
.avatar-uploader .el-upload:hover { border-color: #409EFF; }
.avatar-uploader-icon { font-size: 28px; color: #8c939d; width: 100px; height: 100px; text-align: center; line-height: 100px; }
.avatar { width: 100px; height: 100px; display: block; object-fit: cover; }
.pagination-container { margin-top: 15px; display: flex; justify-content: flex-end; }
</style>