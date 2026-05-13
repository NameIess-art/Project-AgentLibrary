<template>
  <div class="book-list">
    <!-- 顶部搜索栏 -->
    <el-card class="search-box">
      <el-form :inline="true" :model="searchForm">
        <el-form-item label="图书查询">
          <el-input v-model="searchForm.name" placeholder="书名/条码" clearable @clear="handleSearch" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button type="success" @click="handleAdd" v-if="isAdmin">新书入库</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 图书表格 -->
    <el-card class="table-box">
      <el-table :data="bookList" stripe style="width: 100%" v-loading="loading" border height="600">
        <el-table-column type="expand">
          <template #default="props">
            <div style="padding: 10px; display: flex; gap: 20px;">
              <div v-if="props.row.bkCover">
                <img :src="'data:image/jpeg;base64,' + props.row.bkCover" style="width: 100px; height: 140px; object-fit: cover; border: 1px solid #ddd;" />
              </div>
              <div>
                <p><strong>分类号:</strong> {{ props.row.bkCatalog }}</p>
                <p><strong>出版日期:</strong> {{ formatDate(props.row.bkDatePress) }}</p>
                <p><strong>页数:</strong> {{ props.row.bkPages }}</p>
                <p><strong>简介:</strong> {{ props.row.bkBrief }}</p>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="bkId" label="ID" width="70" align="center" />
        <el-table-column prop="bkCode" label="条码号" width="120" show-overflow-tooltip />
        <el-table-column prop="bkName" label="书名" min-width="150" show-overflow-tooltip />
        <el-table-column prop="bkAuthor" label="作者" width="120" show-overflow-tooltip />
        <el-table-column prop="bkPress" label="出版社" width="150" show-overflow-tooltip />
        <el-table-column prop="bkPrice" label="价格" width="80" align="center">
          <template #default="scope">¥{{ scope.row.bkPrice }}</template>
        </el-table-column>
        <el-table-column prop="bkStatus" label="状态" width="90" align="center">
          <template #default="scope">
            <el-tag :type="getStatusColor(scope.row.bkStatus)">{{ scope.row.bkStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" align="center">
          <template #default="scope">
            <div class="op-buttons">
              <!-- 管理员可见的操作 -->
              <template v-if="isAdmin">
                <el-button size="small" type="primary" link @click="handleEdit(scope.row)">编辑</el-button>
                <el-button size="small" type="danger" link @click="handleDelete(scope.row)">删除</el-button>
                <el-button size="small" type="warning" plain @click="handleBorrow(scope.row)" v-if="scope.row.bkStatus === '在馆'">借阅</el-button>
              </template>

              <!-- 普通用户可见的操作：只有预约 -->
              <template v-else>
                <el-button size="small" type="primary" plain @click="handleReserve(scope.row)" v-if="scope.row.bkStatus === '在馆'">预约</el-button>
                <el-button size="small" type="info" disabled v-else-if="scope.row.bkStatus === '已预约'">已被预约</el-button>
              </template>
            </div>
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

    <!-- 编辑/新增弹窗 -->
    <el-dialog v-model="dialogVisible" :title="form.bkId ? '编辑图书' : '新书入库'" width="700px" top="5vh">
      <el-form :model="form" label-width="90px" :inline="true">
        <el-row>
          <el-col :span="12">
            <el-form-item label="图书条码">
              <el-input v-model="form.bkCode" :disabled="!!form.bkId" placeholder="扫码或输入" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="入库数量" v-if="!form.bkId">
              <el-input-number v-model="form.quantity" :min="1" :max="50" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row>
          <el-col :span="12"><el-form-item label="书名"><el-input v-model="form.bkName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="作者"><el-input v-model="form.bkAuthor" /></el-form-item></el-col>
        </el-row>

        <el-row>
          <el-col :span="12"><el-form-item label="出版社"><el-input v-model="form.bkPress" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="ISBN"><el-input v-model="form.bkIsbn" /></el-form-item></el-col>
        </el-row>

        <el-row>
          <el-col :span="12"><el-form-item label="分类号"><el-input v-model="form.bkCatalog" placeholder="如 TP311" /></el-form-item></el-col>
          <el-col :span="12">
            <el-form-item label="出版日期">
              <el-date-picker v-model="form.bkDatePress" type="date" placeholder="选择日期" style="width: 100%" value-format="YYYY-MM-DD" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row>
          <el-col :span="8">
            <el-form-item label="价格">
              <el-input-number v-model="form.bkPrice" :precision="2" :step="1" :min="0" style="width: 130px;" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="页数">
              <el-input-number v-model="form.bkPages" :min="0" style="width: 130px;" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="语言">
              <el-select v-model="form.bkLanguage" placeholder="选择" style="width: 130px;">
                <el-option label="中文" :value="0" />
                <el-option label="英文" :value="1" />
                <el-option label="其他" :value="2" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="图书封面" style="width: 100%">
          <el-upload
            class="avatar-uploader"
            action="#"
            :show-file-list="false"
            :auto-upload="false"
            :on-change="handleCoverChange"
          >
            <img v-if="form.bkCover" :src="'data:image/jpeg;base64,' + form.bkCover" class="avatar" />
            <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
          </el-upload>
          <div style="font-size: 12px; color: #999;">点击上传封面 (jpg/png)</div>
        </el-form-item>

        <el-form-item label="内容简介" style="width: 100%">
          <el-input v-model="form.bkBrief" type="textarea" rows="3" style="width: 560px;" />
        </el-form-item>

      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm">确定保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import dayjs from 'dayjs'

const loading = ref(false)
const dialogVisible = ref(false)
const bookList = ref([])
const searchForm = reactive({ name: '' })
const isAdmin = ref(false)
const currentUserId = ref(0)
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

const form = reactive({
  bkId: null, bkCode: '', bkName: '', bkAuthor: '',
  bkPress: '', bkIsbn: '', bkPrice: 0, bkBrief: '', 
  bkCatalog: '', bkDatePress: '', bkPages: 0, bkLanguage: 0,
  bkCover: '', quantity: 1
})

const fetchBooks = async () => {
  loading.value = true
  try {
    const res = await axios.get('http://localhost:8080/book/list', {
      params: { name: searchForm.name, pageNum: currentPage.value, pageSize: pageSize.value }
    })
    if (res.data.code === 200) {
      bookList.value = res.data.data.list
      total.value = res.data.data.total
    }
  } catch (e) { ElMessage.error('加载失败') } finally { loading.value = false }
}

const handleCoverChange = (file) => {
  const reader = new FileReader()
  reader.readAsDataURL(file.raw)
  reader.onload = () => {
    form.bkCover = reader.result.split(',')[1]
  }
}

const handleSearch = () => { currentPage.value = 1; fetchBooks(); }

// ★★★ 新增：分页事件处理 ★★★
const handleSizeChange = (val) => {
  pageSize.value = val
  fetchBooks()
}
const handleCurrentChange = (val) => {
  currentPage.value = val
  fetchBooks()
}

const handleAdd = () => {
  Object.assign(form, { 
    bkId: null, bkCode: '', bkName: '', bkAuthor: '', bkPress: '', bkIsbn: '', 
    bkPrice: 0, bkBrief: '', bkCatalog: '', bkDatePress: '', bkPages: 0, 
    bkLanguage: 0, bkCover: '', quantity: 1 
  })
  dialogVisible.value = true
}
const handleEdit = (row) => { 
  Object.assign(form, row)
  if(form.bkDatePress && Array.isArray(form.bkDatePress)) {
      form.bkDatePress = dayjs(new Date(form.bkDatePress[0], form.bkDatePress[1]-1, form.bkDatePress[2])).format('YYYY-MM-DD')
  } else if (form.bkDatePress) {
      form.bkDatePress = dayjs(form.bkDatePress).format('YYYY-MM-DD')
  }
  form.quantity = 1
  dialogVisible.value = true 
}

const submitForm = async () => {
  if (!form.bkName || !form.bkCode) return ElMessage.warning('请填写书名和条码')
  try {
    const url = form.bkId ? 'http://localhost:8080/book/update' : 'http://localhost:8080/book/add'
    const res = await axios.post(url, form)
    if (res.data.code === 200) {
      ElMessage.success('操作成功')
      dialogVisible.value = false
      fetchBooks()
    } else { ElMessage.error(res.data.msg) }
  } catch (e) { ElMessage.error('操作失败') }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定删除？', '警告', { type: 'warning' })
    await axios.post('http://localhost:8080/book/delete', { id: row.bkId })
    ElMessage.success('删除成功')
    fetchBooks()
  } catch (e) {}
}

const handleBorrow = async (row) => {
  let targetRdId = null;
  try {
    const { value } = await ElMessageBox.prompt('请输入读者借书证号', '管理员操作', {
      confirmButtonText: '确定', cancelButtonText: '取消', 
      inputPattern: /^\d+$/, inputErrorMessage: '请输入数字ID'
    })
    targetRdId = parseInt(value)
  } catch (e) { return; }

  try {
    const res = await axios.post('http://localhost:8080/borrow/borrow', { rdId: targetRdId, bkCode: row.bkCode })
    if(res.data.code === 200) { ElMessage.success('借阅成功'); fetchBooks(); } else { ElMessage.error(res.data.msg); }
  } catch (e) { ElMessage.error('请求失败') }
}

const handleReserve = async (row) => {
  try {
    await ElMessageBox.confirm('确定预约？预约后请在3天内取书。', '预约提示')
    const res = await axios.post('http://localhost:8080/borrow/reserve', { rdId: currentUserId.value, bkCode: row.bkCode })
    if(res.data.code === 200) { ElMessage.success('预约成功'); fetchBooks(); } else { ElMessage.error(res.data.msg); }
  } catch (e) {}
}

const getStatusColor = (s) => s === '在馆' ? 'success' : (s === '已预约' ? 'primary' : 'warning')
const formatDate = (d) => d ? dayjs(d).format('YYYY-MM-DD') : ''

onMounted(() => {
  const user = JSON.parse(localStorage.getItem('user'))
  if (user) { 
    currentUserId.value = user.rdId; 
    isAdmin.value = (user.rdAdminRoles && user.rdAdminRoles > 0); 
  }
  fetchBooks()
})
</script>

<style scoped>
.avatar-uploader .el-upload { border: 1px dashed #d9d9d9; border-radius: 6px; cursor: pointer; position: relative; overflow: hidden; }
.avatar-uploader .el-upload:hover { border-color: #409EFF; }
.avatar-uploader-icon { font-size: 28px; color: #8c939d; width: 100px; height: 140px; text-align: center; line-height: 140px; }
.avatar { width: 100px; height: 140px; display: block; object-fit: cover; }
.pagination-container { margin-top: 15px; display: flex; justify-content: flex-end; }
.op-buttons { display: flex; gap: 5px; justify-content: center; }
</style>