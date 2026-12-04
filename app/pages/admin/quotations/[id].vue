<template><QuotationEditor :quotation-id="Number(route.params.id)" /></template>
<script setup>definePageMeta({ layout: 'admin' }); const route = useRoute()</script>
