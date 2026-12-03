<template>
  <div class="quotation-page">
    <div class="page-header no-print">
      <div>
        <div class="flex items-center gap-3">
          <h1>报价单 {{ form.quoteNo || '新建' }}</h1>
          <el-tag :type="confirmed ? 'success' : 'warning'">{{ confirmed ? '已确认' : '草稿' }}</el-tag>
          <span class="save-state">{{ saveState }}</span>
        </div>
        <p>客户、产品、价格与条款集中在一页完成</p>
      </div>
      <div class="flex gap-2">
        <el-button @click="router.push('/admin/quotations')">返回记录</el-button>
        <el-button @click="printQuote" :disabled="!form.items.length">预览 / 导出 PDF</el-button>
        <el-button v-if="!confirmed" type="primary" :loading="saving" @click="save(true)">保存报价</el-button>
        <el-button v-if="form.id && !confirmed" type="success" @click="confirmQuote">确认报价</el-button>
      </div>
    </div>

    <div class="editor-grid no-print">
      <div class="space-y-4">
        <el-card shadow="never" class="panel-card">
          <template #header><div class="section-title"><span>1</span> 客户信息</div></template>
          <el-form label-position="top">
            <el-form-item label="从客户库选择">
              <el-select v-model="form.customerId" filterable remote clearable class="w-full" placeholder="搜索公司名称"
                :remote-method="searchCustomers" :loading="customerLoading" @visible-change="openCustomerSelect" @change="selectCustomer">
                <el-option v-for="c in customers" :key="c.id" :label="`${c.name}${c.country ? ' · ' + c.country : ''}`" :value="c.id" />
                <template #footer>
                  <el-button v-if="customers.length < customerTotal" text type="primary" class="load-more-btn" :loading="customerLoading" @click.stop="loadCustomers(false)">点击再加载 30 条</el-button>
                  <div v-else class="load-tip">已加载全部</div>
                </template>
              </el-select>
            </el-form-item>
            <div class="form-grid">
              <el-form-item label="公司名称"><el-input v-model="form.customerCompany" /></el-form-item>
              <el-form-item label="联系人">
                <el-select v-if="contacts.length" v-model="selectedContactId" clearable filterable class="w-full" @change="selectContact">
                  <el-option v-for="c in contacts" :key="c.id" :label="c.name" :value="c.id" />
                </el-select>
                <el-input v-else v-model="form.customerContact" />
              </el-form-item>
              <el-form-item label="邮箱"><el-input v-model="form.customerEmail" /></el-form-item>
              <el-form-item label="电话"><el-input v-model="form.customerPhone" /></el-form-item>
              <el-form-item label="国家"><el-input v-model="form.customerCountry" /></el-form-item>
              <el-form-item label="地址"><el-input v-model="form.customerAddress" /></el-form-item>
            </div>
            <el-checkbox v-if="!form.customerId" v-model="saveCustomer">同时保存到客户数据库</el-checkbox>
          </el-form>
        </el-card>

        <el-card shadow="never" class="panel-card">
          <template #header>
            <div class="flex justify-between items-center">
              <div class="section-title"><span>2</span> 产品与价格</div>
              <div class="flex gap-2">
                <el-select v-model="selectedProductId" filterable remote clearable placeholder="搜索产品型号或名称" class="!w-64"
                  :remote-method="searchProducts" :loading="productLoading" @visible-change="openProductSelect">
                  <el-option v-for="p in products" :key="p.id" :label="`${p.nameEn || p.nameZh}${p.slug ? ' · ' + p.slug : ''}`" :value="p.id" />
                  <template #footer>
                    <el-button v-if="products.length < productTotal" text type="primary" class="load-more-btn" :loading="productLoading" @click.stop="loadProducts(false)">点击再加载 30 条</el-button>
                    <div v-else class="load-tip">已加载全部</div>
                  </template>
                </el-select>
                <el-button type="primary" plain @click="addLibraryProduct">添加产品</el-button>
                <el-button @click="addManualProduct">手动添加</el-button>
              </div>
            </div>
          </template>
          <el-table :data="form.items" class="items-table" empty-text="请添加至少一个产品">
            <el-table-column label="产品" min-width="210">
              <template #default="{ row }">
                <div class="product-cell">
                  <img v-if="row.imageUrl" :src="fullImage(row.imageUrl)" />
                  <div class="flex-1">
                    <el-input v-model="row.productName" placeholder="Product name" />
                    <el-input v-model="row.model" class="mt-1" placeholder="Model" />
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="规格" min-width="150"><template #default="{ row }"><el-input v-model="row.specification" type="textarea" :rows="2" /></template></el-table-column>
            <el-table-column label="数量" width="105"><template #default="{ row }"><el-input-number v-model="row.quantity" :min="0.01" :precision="2" controls-position="right" /></template></el-table-column>
            <el-table-column :label="`单价 (${form.currency})`" width="125"><template #default="{ row }"><el-input-number v-model="row.unitPrice" :min="0" :precision="2" :controls="false" /></template></el-table-column>
            <el-table-column label="折扣 %" width="100"><template #default="{ row }"><el-input-number v-model="row.discountRate" :min="0" :max="100" :precision="2" :controls="false" /></template></el-table-column>
            <el-table-column label="采购成本" width="125"><template #default="{ row }"><el-input-number v-model="row.purchaseCost" :min="0" :precision="2" :controls="false" /></template></el-table-column>
            <el-table-column label="小计" width="110"><template #default="{ row }">{{ money(lineTotal(row)) }}</template></el-table-column>
            <el-table-column width="55"><template #default="{ $index }"><el-button text type="danger" @click="form.items.splice($index, 1)">×</el-button></template></el-table-column>
          </el-table>
        </el-card>

        <el-card shadow="never" class="panel-card">
          <template #header><div class="section-title"><span>3</span> 报价条款</div></template>
          <div class="form-grid">
            <el-form-item label="付款方式"><el-input v-model="form.paymentTerms" /></el-form-item>
            <el-form-item label="交货时间"><el-input v-model="form.deliveryTime" /></el-form-item>
            <el-form-item label="质保期"><el-input v-model="form.warranty" /></el-form-item>
            <el-form-item label="有效期（天）"><el-input-number v-model="form.validityDays" :min="1" class="w-full" /></el-form-item>
          </div>
          <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="3" /></el-form-item>
        </el-card>
      </div>

      <aside>
        <el-card shadow="never" class="panel-card sticky-summary">
          <template #header><div class="section-title"><span>4</span> 金额汇总</div></template>
          <el-form label-position="top">
            <div class="form-grid compact">
              <el-form-item label="币种"><el-select v-model="form.currency"><el-option v-for="c in currencies" :key="c" :value="c" /></el-select></el-form-item>
              <el-form-item label="贸易条款"><el-select v-model="form.incoterm"><el-option v-for="c in incoterms" :key="c" :value="c" /></el-select></el-form-item>
            </div>
            <el-form-item label="运费"><el-input-number v-model="form.freight" :min="0" :precision="2" :controls="false" class="w-full" /></el-form-item>
            <el-form-item label="整单优惠"><el-input-number v-model="form.discount" :min="0" :precision="2" :controls="false" class="w-full" /></el-form-item>
          </el-form>
          <div class="summary-lines">
            <div><span>产品小计</span><b>{{ form.currency }} {{ money(subtotal) }}</b></div>
            <div><span>运费</span><b>{{ money(form.freight) }}</b></div>
            <div><span>优惠</span><b>- {{ money(form.discount) }}</b></div>
            <div class="total"><span>报价总额</span><b>{{ form.currency }} {{ money(total) }}</b></div>
          </div>
          <div class="profit-box">
            <div><span>总采购成本</span><b>{{ money(totalCost) }}</b></div>
            <div><span>预计利润</span><b :class="profit >= 0 ? 'positive' : 'negative'">{{ money(profit) }}</b></div>
            <div><span>毛利率</span><b>{{ margin.toFixed(2) }}%</b></div>
            <small>仅内部可见，不会显示在客户 PDF 中</small>
          </div>
        </el-card>
      </aside>
    </div>

    <div class="quote-print">
      <header class="print-header">
        <img src="/logo.jpg" alt="SpeSense" />
        <div><h1>QUOTATION</h1><p>{{ form.quoteNo || 'DRAFT' }}</p></div>
      </header>
      <div class="print-meta"><div><strong>TO</strong><p>{{ form.customerCompany }}</p><p>{{ form.customerContact }}</p><p>{{ form.customerEmail }}</p><p>{{ form.customerAddress }}</p><p>{{ form.customerCountry }}</p></div><div><strong>FROM</strong><p>SpeSense</p><p>Professional Optical & Sensing Solutions</p><p>www.specsense.com</p><p>Date: {{ quoteDate }}</p><p>Validity: {{ form.validityDays }} days</p></div></div>
      <table class="print-table"><thead><tr><th>#</th><th>Product / Model</th><th>Specification</th><th>Qty</th><th>Unit Price</th><th>Total</th></tr></thead><tbody><tr v-for="(item,i) in form.items" :key="i"><td>{{ i+1 }}</td><td><b>{{ item.productName }}</b><br>{{ item.model }}</td><td>{{ item.specification }}</td><td>{{ item.quantity }}</td><td>{{ form.currency }} {{ money(item.unitPrice) }}</td><td>{{ form.currency }} {{ money(lineTotal(item)) }}</td></tr></tbody></table>
      <div class="print-total"><p>Subtotal: {{ form.currency }} {{ money(subtotal) }}</p><p>Freight ({{ form.incoterm }}): {{ form.currency }} {{ money(form.freight) }}</p><p v-if="n(form.discount)">Discount: - {{ form.currency }} {{ money(form.discount) }}</p><h2>TOTAL: {{ form.currency }} {{ money(total) }}</h2></div>
      <div class="print-terms"><h3>Commercial Terms</h3><p><b>Payment:</b> {{ form.paymentTerms }}</p><p><b>Delivery:</b> {{ form.deliveryTime }}</p><p><b>Warranty:</b> {{ form.warranty }}</p><p v-if="form.remark"><b>Remarks:</b> {{ form.remark }}</p></div>
      <footer>Thank you for your inquiry. We look forward to working with you.</footer>
    </div>
  </div>
</template>

<script setup>
import { useCrmApi } from '~/composables/useCrm'

const props = defineProps({ quotationId: { type: Number, default: 0 } })
const api = useCrmApi()
const config = useRuntimeConfig()
const router = useRouter()
const customers = ref([]), contacts = ref([]), products = ref([])
const customerLoading = ref(false), productLoading = ref(false)
const customerPage = ref(1), productPage = ref(1), customerTotal = ref(0), productTotal = ref(0)
const customerKeyword = ref(''), productKeyword = ref('')
const selectedContactId = ref(), selectedProductId = ref(), saveCustomer = ref(false)
const saving = ref(false), loading = ref(true), saveState = ref('尚未保存')
const syncing = ref(false)
let saveTimer
let editRevision = 0
let customerSearchTimer, productSearchTimer
const currencies = ['USD', 'EUR', 'CNY']
const incoterms = ['EXW', 'FOB', 'CFR', 'CIF']
const emptyItem = () => ({ productId: null, productName: '', model: '', specification: '', imageUrl: '', quantity: 1, unitPrice: 0, discountRate: 0, purchaseCost: 0, remark: '' })
const form = reactive({ id: null, quoteNo: '', status: 'DRAFT', customerId: null, customerCompany: '', customerContact: '', customerEmail: '', customerCountry: '', customerAddress: '', customerPhone: '', currency: 'USD', incoterm: 'FOB', freight: 0, discount: 0, paymentTerms: '30% deposit, balance before shipment.', deliveryTime: '2–4 weeks after receipt of deposit.', warranty: '12 months from shipment date.', validityDays: 30, remark: '', items: [] })
const confirmed = computed(() => form.status === 'CONFIRMED')
const n = v => Number(v || 0)
const lineTotal = row => n(row.quantity) * n(row.unitPrice) * (1 - n(row.discountRate) / 100)
const subtotal = computed(() => form.items.reduce((s, row) => s + lineTotal(row), 0))
const total = computed(() => Math.max(0, subtotal.value + n(form.freight) - n(form.discount)))
const totalCost = computed(() => form.items.reduce((s, row) => s + n(row.purchaseCost) * n(row.quantity), 0))
const profit = computed(() => total.value - totalCost.value - n(form.freight))
const margin = computed(() => total.value ? profit.value / total.value * 100 : 0)
const money = v => n(v).toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
const quoteDate = computed(() => (form.createdAt || new Date().toISOString()).slice(0, 10))
const fullImage = url => !url || /^https?:/.test(url) ? url : `${config.public.apiBase}${url}`

const loadCustomers = async (reset = false) => {
  if (customerLoading.value) return
  if (reset) { customerPage.value = 1; customers.value = [] }
  if (!reset && customers.value.length >= customerTotal.value) return
  customerLoading.value = true
  try {
    const res = await api.customers({ keyword: customerKeyword.value, page: customerPage.value, pageSize: 30 })
    const rows = res.data?.data || []
    const existing = new Set(customers.value.map(x => x.id))
    customers.value.push(...rows.filter(x => !existing.has(x.id)))
    customerTotal.value = Number(res.data?.total || 0)
    if (customers.value.length < customerTotal.value) customerPage.value++
  } finally { customerLoading.value = false }
}
const loadProducts = async (reset = false) => {
  if (productLoading.value) return
  if (reset) { productPage.value = 1; products.value = [] }
  if (!reset && products.value.length >= productTotal.value) return
  productLoading.value = true
  try {
    const res = await $fetch(`${config.public.apiBase}/api/admin/products/page`, { headers: api.headers(), params: { keyword: productKeyword.value, page: productPage.value, pageSize: 30 } })
    const rows = res.data?.data || []
    const existing = new Set(products.value.map(x => x.id))
    products.value.push(...rows.filter(x => !existing.has(x.id)))
    productTotal.value = Number(res.data?.total || 0)
    if (products.value.length < productTotal.value) productPage.value++
  } finally { productLoading.value = false }
}
const searchCustomers = keyword => { customerKeyword.value = keyword || ''; clearTimeout(customerSearchTimer); customerSearchTimer = setTimeout(() => loadCustomers(true), 300) }
const searchProducts = keyword => { productKeyword.value = keyword || ''; clearTimeout(productSearchTimer); productSearchTimer = setTimeout(() => loadProducts(true), 300) }
const openCustomerSelect = visible => { if (visible && !customers.value.length) loadCustomers(true) }
const openProductSelect = visible => { if (visible && !products.value.length) loadProducts(true) }

const selectCustomer = async id => {
  contacts.value = []; selectedContactId.value = undefined
  if (!id) return
  const c = customers.value.find(x => x.id === id)
  if (c) Object.assign(form, { customerCompany: c.name || '', customerCountry: c.country || '', customerAddress: c.address || '' })
  contacts.value = (await api.contacts(id)).data || []
  if (contacts.value.length === 1) { selectedContactId.value = contacts.value[0].id; selectContact(selectedContactId.value) }
}
const selectContact = id => { const c = contacts.value.find(x => x.id === id); if (c) Object.assign(form, { customerContact: c.name || '', customerEmail: c.email || '', customerPhone: c.phone || '' }) }
const addLibraryProduct = () => { const p = products.value.find(x => x.id === selectedProductId.value); if (!p) return ElMessage.warning('请先选择产品'); form.items.push({ ...emptyItem(), productId: p.id, productName: p.nameEn || p.nameZh, model: p.slug || '', specification: Object.entries(p.specs || {}).map(([k,v]) => `${k}: ${v}`).join('; '), imageUrl: p.imageUrl || '' }); selectedProductId.value = undefined }
const addManualProduct = () => form.items.push(emptyItem())

const ensureCustomer = async () => {
  if (!saveCustomer.value || form.customerId || !form.customerCompany) return
  const res = await api.createCustomer({ name: form.customerCompany, country: form.customerCountry, address: form.customerAddress, source: 'existing', status: 'active' })
  form.customerId = res.data?.id
  if (form.customerId && (form.customerContact || form.customerEmail || form.customerPhone)) await api.createContact({ customerId: form.customerId, name: form.customerContact || form.customerCompany, email: form.customerEmail, phone: form.customerPhone })
  saveCustomer.value = false
}
const save = async notify => {
  if (confirmed.value || saving.value) return
  if (!form.customerCompany && !form.items.length) return
  saving.value = true; saveState.value = '正在保存…'
  let requestRevision = editRevision
  try {
    await ensureCustomer()
    requestRevision = editRevision
    const res = form.id ? await api.updateQuotation(form.id, form) : await api.createQuotation(form)
    const saved = res.data || {}
    syncing.value = true
    // Do not replace the whole form with the response. The user may have continued
    // typing while this request was in flight, so only merge server-owned metadata.
    form.id = saved.id ?? form.id
    form.quoteNo = saved.quoteNo ?? form.quoteNo
    form.status = saved.status ?? form.status
    form.createdAt = saved.createdAt ?? form.createdAt
    form.updatedAt = saved.updatedAt ?? form.updatedAt
    await nextTick()
    syncing.value = false
    saveState.value = `已自动保存 ${new Date().toLocaleTimeString('zh-CN', { hour:'2-digit', minute:'2-digit' })}`
    if (notify) ElMessage.success('报价已保存')
  } catch (e) { saveState.value = '保存失败'; if (notify) ElMessage.error(e?.data?.message || '保存失败') }
  finally {
    syncing.value = false
    saving.value = false
    // If any field changed during the request, persist that newer version too.
    if (!confirmed.value && editRevision !== requestRevision) {
      clearTimeout(saveTimer)
      saveTimer = setTimeout(() => save(false), 300)
    }
  }
}
const confirmQuote = async () => { if (!form.customerCompany || !form.items.length) return ElMessage.warning('请完善客户并添加产品'); await save(false); await ElMessageBox.confirm('确认后报价内容将锁定，是否继续？', '确认报价'); const res = await api.confirmQuotation(form.id); Object.assign(form, res.data || {}); ElMessage.success('报价已确认') }
const printQuote = () => window.print()

watch(form, () => { if (loading.value || syncing.value || confirmed.value) return; editRevision++; saveState.value = '有未保存更改'; clearTimeout(saveTimer); saveTimer = setTimeout(() => save(false), 1200) }, { deep: true })
onBeforeUnmount(() => { clearTimeout(saveTimer); clearTimeout(customerSearchTimer); clearTimeout(productSearchTimer) })
onMounted(async () => {
  if (!localStorage.getItem('admin_token')) return navigateTo('/admin/login')
  await Promise.all([loadCustomers(true), loadProducts(true)])
  if (props.quotationId) { const res = await api.quotation(props.quotationId); Object.assign(form, res.data || {}); if (form.customerId) { if (!customers.value.some(c => c.id === form.customerId)) customers.value.unshift({ id: form.customerId, name: form.customerCompany, country: form.customerCountry, address: form.customerAddress }); await selectCustomer(form.customerId) } saveState.value = '已加载' }
  loading.value = false
})
</script>

<style scoped>
.quotation-page{max-width:1600px;margin:auto}.page-header{display:flex;justify-content:space-between;align-items:center;background:linear-gradient(135deg,#eff6ff,#fff);border:1px solid #dbeafe;border-radius:14px;padding:20px 24px;margin-bottom:16px}.page-header h1{font-size:24px;font-weight:700;color:#172554}.page-header p,.save-state{color:#64748b;font-size:13px}.editor-grid{display:grid;grid-template-columns:minmax(0,1fr) 330px;gap:16px}.panel-card{border:0;border-radius:14px}.section-title{font-weight:700;color:#1e3a8a;display:flex;align-items:center;gap:8px}.section-title span{width:26px;height:26px;border-radius:8px;background:#2563eb;color:#fff;display:inline-flex;align-items:center;justify-content:center}.form-grid{display:grid;grid-template-columns:1fr 1fr;gap:0 14px}.form-grid.compact{gap:8px}.product-cell{display:flex;gap:8px;align-items:center}.product-cell img{width:48px;height:48px;object-fit:cover;border-radius:6px;border:1px solid #e2e8f0}.items-table :deep(.el-input-number){width:100%}.sticky-summary{position:sticky;top:12px}.summary-lines>div,.profit-box>div{display:flex;justify-content:space-between;padding:9px 0}.summary-lines .total{border-top:1px solid #dbeafe;margin-top:8px;padding-top:16px;color:#1d4ed8;font-size:18px}.profit-box{margin-top:16px;padding:14px;background:#f8fafc;border-radius:10px;border:1px dashed #cbd5e1}.profit-box small{display:block;color:#94a3b8;margin-top:10px}.positive{color:#059669}.negative{color:#dc2626}.quote-print{display:none}
.load-tip{text-align:center;color:#94a3b8;font-size:12px;padding:4px 0}
.load-more-btn{width:100%;margin:0!important}
@media(max-width:1100px){.editor-grid{grid-template-columns:1fr}.sticky-summary{position:static}}
@media print{.no-print,:global(.admin-aside),:global(.admin-header){display:none!important}:global(.admin-main){padding:0!important;background:#fff!important}:global(.el-main){overflow:visible!important}.quote-print{display:block;color:#172033;font-family:Arial,sans-serif;padding:12mm}.print-header{display:flex;justify-content:space-between;align-items:center;border-bottom:3px solid #1557a5;padding-bottom:16px}.print-header img{width:155px;max-height:60px;object-fit:contain}.print-header h1{font-size:30px;color:#1557a5;margin:0}.print-header p{text-align:right}.print-meta{display:grid;grid-template-columns:1fr 1fr;gap:40px;margin:28px 0}.print-meta strong{color:#1557a5}.print-meta p{margin:5px 0}.print-table{width:100%;border-collapse:collapse;font-size:12px}.print-table th{background:#1557a5;color:#fff;text-align:left;padding:9px}.print-table td{border-bottom:1px solid #dbe3ee;padding:9px;vertical-align:top}.print-total{margin:22px 0 20px auto;width:310px;text-align:right}.print-total p{margin:6px}.print-total h2{color:#1557a5;border-top:2px solid #1557a5;padding-top:10px}.print-terms{border-top:1px solid #cbd5e1;padding-top:12px}.print-terms p{margin:7px 0;font-size:12px}.quote-print footer{text-align:center;color:#64748b;margin-top:35px;padding-top:12px;border-top:1px solid #e2e8f0;font-size:12px}@page{size:A4;margin:8mm}}
</style>
