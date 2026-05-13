<template>
  <el-container class="layout-container">
    <el-aside width="200px">
      <div class="logo">
        <el-icon style="margin-right: 8px; font-size: 20px;"><Reading /></el-icon>
        <span>图书管理系统</span>
      </div>

      <el-menu
        active-text-color="#ffd04b"
        background-color="#304156"
        class="el-menu-vertical-demo"
        :default-active="$route.path"
        text-color="#bfcbd9"
        unique-opened
        router
      >
        <el-menu-item index="/book">
          <el-icon><Notebook /></el-icon>
          <span>图书管理</span>
        </el-menu-item>

        <el-menu-item index="/agent" v-if="hasRole(2)">
          <el-icon><ChatDotRound /></el-icon>
          <span>智能助手</span>
        </el-menu-item>

        <el-menu-item index="/borrow" v-if="hasRole(4)">
          <el-icon><List /></el-icon>
          <span>借阅管理</span>
        </el-menu-item>

        <el-menu-item index="/reader" v-if="hasRole(1)">
          <el-icon><User /></el-icon>
          <span>用户管理</span>
        </el-menu-item>

        <el-menu-item index="/myborrow">
          <el-icon><Collection /></el-icon>
          <span>我的借阅</span>
        </el-menu-item>

        <el-menu-item index="/myreserve">
          <el-icon><Calendar /></el-icon>
          <span>我的预约</span>
        </el-menu-item>

        <el-menu-item index="/statistics" v-if="hasRole(32)">
          <el-icon><DataLine /></el-icon>
          <span>统计与报表</span>
        </el-menu-item>

        <el-sub-menu index="system" v-if="hasRole(8)">
          <template #title>
            <el-icon><Setting /></el-icon>
            <span>系统管理</span>
          </template>
          <el-menu-item index="/user">用户权限</el-menu-item>
          <el-menu-item index="/readertype">读者类型</el-menu-item>
          <el-menu-item index="/backup" v-if="hasRole(64)">数据备份</el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header>
        <div class="header-left"></div>
        <div class="header-right">
          <div class="user-info">
            <span class="user-name">{{ userName }}</span>
            <el-tag size="small" effect="plain" style="margin-right: 15px">
              {{ roleName }}
            </el-tag>
          </div>
          <el-dropdown @command="handleCommand">
            <span class="el-dropdown-link">
              <el-avatar :size="32" src="https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png" />
              <el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="pwd">修改密码</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main>
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>

    <el-dialog v-model="pwdDialogVisible" title="修改密码" width="400px" :close-on-click-modal="false">
      <el-form :model="pwdForm" :rules="pwdRules" ref="pwdFormRef" label-width="80px">
        <el-form-item label="旧密码" prop="oldPwd">
          <el-input v-model="pwdForm.oldPwd" type="password" show-password placeholder="请输入当前密码" />
        </el-form-item>
        <el-form-item label="新密码" prop="newPwd">
          <el-input v-model="pwdForm.newPwd" type="password" show-password placeholder="请输入新密码" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPwd">
          <el-input v-model="pwdForm.confirmPwd" type="password" show-password placeholder="请再次输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="pwdDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitPwd">确认修改</el-button>
        </span>
      </template>
    </el-dialog>
  </el-container>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowDown,
  Calendar,
  ChatDotRound,
  Collection,
  DataLine,
  List,
  Notebook,
  Reading,
  Setting,
  User
} from '@element-plus/icons-vue'

const router = useRouter()
const userName = ref('用户')
const userRole = ref(0)
const currentUserId = ref(0)
const pwdDialogVisible = ref(false)
const pwdFormRef = ref(null)
const pwdForm = reactive({ oldPwd: '', newPwd: '', confirmPwd: '' })

const pwdRules = {
  oldPwd: [{ required: true, message: '请输入旧密码', trigger: 'blur' }],
  newPwd: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于 6 位', trigger: 'blur' }
  ],
  confirmPwd: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        value !== pwdForm.newPwd ? callback(new Error('两次输入密码不一致')) : callback()
      },
      trigger: 'blur'
    }
  ]
}

const hasRole = (needed) => (userRole.value & 8) > 0 || (userRole.value & needed) > 0

const roleName = computed(() => {
  if ((userRole.value & 8) > 0) return '系统管理员'
  if (userRole.value > 0) return '图书管理员'
  return '普通读者'
})

onMounted(() => {
  const userStr = localStorage.getItem('user')
  if (userStr) {
    const user = JSON.parse(userStr)
    userName.value = user.rdName
    userRole.value = user.rdAdminRoles || 0
    currentUserId.value = user.rdId
  } else {
    router.push('/login')
  }
})

const handleCommand = (command) => {
  if (command === 'logout') handleLogout()
  else if (command === 'pwd') openPwdDialog()
}

const handleLogout = () => {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', {
    confirmButtonText: '退出',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    localStorage.removeItem('user')
    router.push('/login')
    ElMessage.success('已退出登录')
  }).catch(() => {})
}

const openPwdDialog = () => {
  pwdForm.oldPwd = ''
  pwdForm.newPwd = ''
  pwdForm.confirmPwd = ''
  pwdDialogVisible.value = true
}

const submitPwd = async () => {
  if (!pwdFormRef.value) return
  await pwdFormRef.value.validate(async (valid) => {
    if (!valid) return
    try {
      const res = await axios.post('http://localhost:8080/reader/changePwd', {
        rdId: currentUserId.value,
        oldPwd: pwdForm.oldPwd,
        newPwd: pwdForm.newPwd
      })
      if (res.data.code === 200) {
        ElMessage.success('密码修改成功，请重新登录')
        pwdDialogVisible.value = false
        localStorage.removeItem('user')
        router.push('/login')
      } else {
        ElMessage.error(res.data.msg)
      }
    } catch (e) {
      ElMessage.error(`请求失败：${e.message}`)
    }
  })
}
</script>

<style scoped>
.layout-container { height: 100vh; }
.el-aside { background-color: #304156; color: #bfcbd9; transition: width 0.3s; overflow-x: hidden; }
.logo { height: 60px; line-height: 60px; background-color: #2b3649; color: #fff; font-weight: 600; font-size: 18px; display: flex; align-items: center; justify-content: center; overflow: hidden; }
.el-menu { border-right: none; }
.el-header { background-color: #fff; border-bottom: 1px solid #e6e6e6; display: flex; align-items: center; justify-content: space-between; padding: 0 20px; box-shadow: 0 1px 4px rgba(0,21,41,.08); }
.header-right { display: flex; align-items: center; }
.user-info { display: flex; align-items: center; margin-right: 15px; }
.user-name { font-size: 14px; color: #606266; margin-right: 8px; }
.el-dropdown-link { cursor: pointer; display: flex; align-items: center; }
.el-main { background-color: #f0f2f5; padding: 20px; }
.fade-enter-active, .fade-leave-active { transition: opacity 0.2s ease; }
.fade-enter-from, .fade-leave-to { opacity: 0; }
</style>
