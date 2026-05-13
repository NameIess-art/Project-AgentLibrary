<template>
  <div class="statistics">
    <el-card class="box-card" style="margin-bottom: 20px;">
      <template #header>
        <div class="card-header">
          <span>📊 综合数据总览</span>
          <el-button type="primary" link @click="fetchAllData">刷新数据</el-button>
        </div>
      </template>
      <el-row :gutter="20">
        <el-col :span="8">
          <el-statistic title="历史总借阅次数" :value="overall.totalBorrow" />
        </el-col>
        <el-col :span="8">
          <el-statistic title="当前借出图书" :value="overall.currentBorrow" value-style="color: #409EFF" />
        </el-col>
        <el-col :span="8">
          <el-statistic title="超期未还图书" :value="overall.overdueBorrow" value-style="color: #F56C6C" />
        </el-col>
      </el-row>
    </el-card>

    <el-tabs type="border-card">
      <!-- 1. 馆藏统计 -->
      <el-tab-pane label="📚 馆藏分布统计">
        <el-table :data="bookStats" stripe border style="width: 100%" height="400">
          <el-table-column type="index" label="序号" width="60" align="center" />
          <el-table-column prop="name" label="图书分类号" width="180" />
          <el-table-column prop="count" label="藏书数量 (本)" width="150" align="center" sortable />
          <el-table-column prop="totalAmount" label="总价值 (元)" width="150" align="center" sortable />
          <el-table-column label="占比图示">
            <template #default="scope">
              <el-progress
                  :percentage="calculatePercent(scope.row.count, totalBooks)"
                  :stroke-width="15"
                  striped
                  striped-flow
              />
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 2. 借阅单位统计 -->
      <el-tab-pane label="🏢 借阅热度(按单位)">
        <el-table :data="deptStats" stripe border style="width: 100%" height="400">
          <el-table-column type="index" label="排名" width="80" align="center" />
          <el-table-column prop="name" label="单位/系部" width="200" />
          <el-table-column prop="count" label="累计借阅次数" width="150" align="center" sortable />
          <el-table-column label="热度条">
            <template #default="scope">
              <el-progress
                  :percentage="calculatePercent(scope.row.count, maxDeptCount, true)"
                  status="success"
              />
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 3. 借阅时段统计 -->
      <el-tab-pane label="⏰ 借阅高峰时段">
        <div class="chart-container" style="padding: 20px;">
          <!-- 简单的柱状图模拟 -->
          <div v-for="item in hourStats" :key="item.hour" style="margin-bottom: 10px; display: flex; align-items: center;">
            <span style="width: 80px; text-align: right; margin-right: 10px; font-weight: bold;">
              {{ item.hour }}:00 - {{ item.hour + 1 }}:00
            </span>
            <div style="flex: 1;">
              <el-progress
                  :percentage="calculatePercent(item.count, maxHourCount, true)"
                  :text-inside="true"
                  :stroke-width="20"
                  :format="() => item.count + ' 次'"
              />
            </div>
          </div>
          <el-empty v-if="hourStats.length === 0" description="暂无借阅时段数据" />
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'

const overall = ref({ totalBorrow: 0, currentBorrow: 0, overdueBorrow: 0 })
const bookStats = ref([])
const deptStats = ref([])
const hourStats = ref([])

// 计算属性：辅助计算百分比
const totalBooks = computed(() => bookStats.value.reduce((sum, item) => sum + item.count, 0))
const maxDeptCount = computed(() => Math.max(...deptStats.value.map(i => i.count), 1))
const maxHourCount = computed(() => Math.max(...hourStats.value.map(i => i.count), 1))

// 辅助函数：计算百分比
// isRelative: 是否相对于最大值计算（用于显示热度），否则相对于总数（用于显示占比）
const calculatePercent = (val, base, isRelative = false) => {
  if (base === 0) return 0
  const p = (val / base) * 100
  return parseFloat(p.toFixed(1))
}

const fetchAllData = async () => {
  try {
    // 并行请求所有接口
    const [resOverall, resBook, resDept, resHour] = await Promise.all([
      axios.get('http://localhost:8080/stat/overall'),
      axios.get('http://localhost:8080/stat/book'),
      axios.get('http://localhost:8080/stat/dept'),
      axios.get('http://localhost:8080/stat/hour')
    ])

    if (resOverall.data.code === 200) overall.value = resOverall.data.data
    if (resBook.data.code === 200) bookStats.value = resBook.data.data
    if (resDept.data.code === 200) deptStats.value = resDept.data.data
    if (resHour.data.code === 200) {
      // 补全 8:00 - 22:00 的数据，防止空缺
      const rawData = resHour.data.data
      const fullData = []
      for (let h = 8; h <= 22; h++) {
        const found = rawData.find(item => item.hour === h)
        fullData.push(found || { hour: h, count: 0 })
      }
      hourStats.value = fullData
    }

    ElMessage.success('报表数据已更新')
  } catch (e) {
    ElMessage.error('获取统计数据失败')
    console.error(e)
  }
}

onMounted(() => {
  fetchAllData()
})
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
</style>