import { createRouter, createWebHistory } from 'vue-router'
import Login from '../views/Login.vue'
import Layout from '../views/Layout.vue'

const router = createRouter({
    history: createWebHistory(import.meta.env.BASE_URL),
    routes: [
        {
            path: '/login',
            name: 'login',
            component: Login
        },
        {
            path: '/',
            component: Layout,
            redirect: '/book',
            children: [
                {
                    path: '/book',
                    name: 'BookList',
                    component: () => import('../views/book/BookList.vue'),
                    meta: { title: '图书管理' }
                },
                {
                    path: '/agent',
                    name: 'AgentChat',
                    component: () => import('../views/agent/AgentChat.vue'),
                    meta: { title: '智能助手' }
                },
                {
                    path: '/reader',
                    name: 'ReaderList',
                    component: () => import('../views/reader/ReaderList.vue'),
                    meta: { title: '读者管理' }
                },
                {
                    path: '/borrow',
                    name: 'BorrowList',
                    component: () => import('../views/borrow/BorrowList.vue'),
                    meta: { title: '借阅管理' }
                },
                {
                    path: '/myborrow',
                    name: 'MyBorrow',
                    component: () => import('../views/borrow/MyBorrow.vue'),
                    meta: { title: '我的借阅' }
                },
                {
                    path: '/myreserve',
                    name: 'MyReserve',
                    component: () => import('../views/borrow/MyReserve.vue'),
                    meta: { title: '我的预约' }
                },
                {
                    path: '/statistics',
                    name: 'Statistics',
                    component: () => import('../views/stat/Statistics.vue'),
                    meta: { title: '统计与报表' }
                },
                {
                    path: '/backup',
                    name: 'BackupManage',
                    component: () => import('../views/user/BackupManage.vue'),
                    meta: { title: '数据备份' }
                },
                {
                    path: '/user',
                    name: 'UserManage',
                    component: () => import('../views/user/UserManage.vue'),
                    meta: { title: '用户权限管理' }
                },
                {
                    path: '/readertype',
                    name: 'ReaderTypeManage',
                    component: () => import('../views/user/ReaderTypeManage.vue'),
                    meta: { title: '读者类型管理' }
                }
            ]
        }
    ]
})

router.beforeEach((to, from, next) => {
    const user = localStorage.getItem('user')
    if (to.path === '/login') {
        next()
        return
    }
    if (!user) {
        next('/login')
    } else {
        next()
    }
})

export default router
