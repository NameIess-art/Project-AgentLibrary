<template>
  <div class="login-container">
    <div class="login-box">
      <h2 style="text-align: center; margin-bottom: 30px;">图书管理系统</h2>
      <el-form :model="form">
        <el-form-item>
          <el-input v-model="form.rdId" placeholder="请输入借书证号" size="large" />
        </el-form-item>
        <el-form-item>
          <el-input v-model="form.rdPwd" type="password" placeholder="请输入密码" size="large" show-password />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" style="width: 100%;" @click="login" :loading="loading" size="large">登 录</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import axios from 'axios'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

const router = useRouter()
const loading = ref(false)
const form = reactive({ rdId: '', rdPwd: '' })

const login = async () => {
  if(!form.rdId || !form.rdPwd) return ElMessage.warning('请输入账号和密码')

  loading.value = true
  try {
    // 发送请求给后端 8080 端口
    const res = await axios.post('http://localhost:8080/reader/login', {
      rdId: parseInt(form.rdId), // 确保转为数字
      rdPwd: form.rdPwd
    })

    if (res.data.code === 200) {
      ElMessage.success('登录成功')
      localStorage.setItem('user', JSON.stringify(res.data.data))
      // 登录成功后跳转 (暂时先不跳，因为还没做主页，只提示成功)
      router.push('/')
      console.log('登录用户信息:', res.data.data)
    } else {
      ElMessage.error(res.data.msg)
    }
  } catch (e) {
    ElMessage.error('连接后端失败')
    console.error(e)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-container { height: 100vh; display: flex; justify-content: center; align-items: center; background-color: #f0f2f5; }
.login-box { width: 350px; padding: 40px; background: white; border-radius: 8px; box-shadow: 0 2px 12px 0 rgba(0,0,0,0.1); }
</style>