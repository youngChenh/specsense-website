<template>
  <div class="page-container">
    <div class="page-header mb-4">
      <div class="header-content">
        <div class="header-icon">
          <svg class="w-6 h-6" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5l5 5v11a2 2 0 01-2 2z" /></svg>
        </div>
        <div><h1 class="text-2xl font-bold text-gray-800">报价记录</h1><p class="text-gray-500 text-sm mt-1">查询、修改草稿、复制报价并导出英文 PDF</p></div>
      </div>
      <el-button type="primary" @click="navigateTo('/admin/quotations/new')">新建报价</el-button>
    </div>
    <el-card shadow="never" class="main-card mb-4">
      <div class="filters">
        <el-input v-model="query.keyword" clearable placeholder="报价编号 / 客户 / 联系人" @keyup.enter="load" />
        <el-select v-model="query.status" clearable placeholder="状态"><el-option label="草稿" value="DRAFT" /><el-option label="已确认" value="CONFIRMED" /></el-select>
        <el-button type="primary" @click="load">查询</el-button><el-button @click="reset">重置</el-button>
      </div>
    </el-card>
    <el-card shadow="never" class="main-card">
      <el-table v-loading="loading" :data="list">
        <el-table-column prop="quoteNo" label="报价编号" min-width="165" />
        <el-table-column prop="customerCompany" label="客户公司" min-width="170" />
        <el-table-column prop="customerContact" label="联系人" width="120" />
        <el-table-column label="金额" width="150"><template #default="{row}"><b>{{ row.currency }} {{ money(row.totalAmount) }}</b></template></el-table-column>
        <el-table-column prop="incoterm" label="条款" width="80" />
        <el-table-column label="状态" width="90"><template #default="{row}"><el-tag :type="row.status === 'CONFIRMED' ? 'success' : 'warning'">{{ row.status === 'CONFIRMED' ? '已确认' : '草稿' }}</el-tag></template></el-table-column>
        <el-table-column prop="ownerName" label="负责人" width="110" />
        <el-table-column prop="updatedAt" label="更新时间" width="165" />
        <el-table-column label="操作" width="210" fixed="right"><template #default="{row}">
          <el-button text type="primary" @click="navigateTo(`/admin/quotations/${row.id}`)">{{ row.status === 'DRAFT' ? '编辑' : '查看/PDF' }}</el-button>
          <el-button text @click="duplicate(row)">复制</el-button>
        </template></el-table-column>
      </el-table>
      <div class="flex justify-end mt-4"><el-pagination v-model:current-page="query.page" :page-size="query.pageSize" :total="total" layout="total, prev, pager, next" @current-change="load" /></div>
    </el-card>
  </div>
</template>
<script setup>
import { useCrmApi } from '~/composables/useCrm'
definePageMeta({ layout: 'admin' })
const api=useCrmApi(), list=ref([]), total=ref(0), loading=ref(false)
const query=reactive({keyword:'',status:'',page:1,pageSize:20})
const money=v=>Number(v||0).toLocaleString('en-US',{minimumFractionDigits:2,maximumFractionDigits:2})
const load=async()=>{loading.value=true;try{const r=await api.quotations(query);list.value=r.data?.data||[];total.value=r.data?.total||0}finally{loading.value=false}}
const reset=()=>{query.keyword='';query.status='';query.page=1;load()}
const duplicate=async row=>{const r=await api.copyQuotation(row.id);ElMessage.success(`已复制为 ${r.data?.quoteNo}`);navigateTo(`/admin/quotations/${r.data?.id}`)}
onMounted(()=>{if(!localStorage.getItem('admin_token'))return navigateTo('/admin/login');load()})
</script>
<style scoped>
.page-header{display:flex;justify-content:space-between;align-items:center;background:#fff;border-radius:12px;padding:20px 24px}.header-content{display:flex;align-items:center;gap:16px}.header-icon{width:48px;height:48px;background:linear-gradient(135deg,#2563eb,#1d4ed8);border-radius:12px;display:flex;align-items:center;justify-content:center;color:#fff}.main-card{border:none;border-radius:12px}.filters{display:grid;grid-template-columns:minmax(260px,1fr) 180px auto auto;gap:12px}
</style>
