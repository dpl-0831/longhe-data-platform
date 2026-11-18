<!--
 页面：溯源信息配置
 路由：/trace/config
 模块：质量溯源（成员B）—— 勾选绑定批次生长期间的数据
-->
<template>
  <div class="page">
    <el-row :gutter="16">
      <el-col :span="10">
        <el-card shadow="never">
          <template #header><span>绑定批次</span></template>
          <el-form label-width="90px">
            <el-form-item label="批次号">
              <el-select v-model="form.batchNo" style="width: 100%">
                <el-option v-for="b in batches" :key="b" :label="b" :value="b" />
              </el-select>
            </el-form-item>
            <template v-if="form.batchNo">
              <el-form-item label="地块">
                <el-input :model-value="batchDetail.parcel" disabled />
              </el-form-item>
              <el-form-item label="作物">
                <el-input :model-value="batchDetail.crop" disabled />
              </el-form-item>
              <el-form-item label="采收日期">
                <el-input :model-value="batchDetail.date" disabled />
              </el-form-item>
            </template>
          </el-form>
        </el-card>
      </el-col>

      <el-col :span="14">
        <el-card shadow="never">
          <template #header><span>勾选溯源展示内容</span></template>
          <el-checkbox-group v-model="form.items" class="item-list">
            <el-checkbox v-for="it in allItems" :key="it" :label="it" border>{{ it }}</el-checkbox>
          </el-checkbox-group>

          <el-divider />
          <div class="tips">
            消费者扫码后，将按勾选项展示该批次生长周期的：农事记录、环境数据快照、农残检测报告等溯源数据（防篡改快照）。
          </div>
          <el-form-item>
            <el-button type="primary" @click="save">保存配置</el-button>
          </el-form-item>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { batchNoList, getBatchByCode } from '@/mock/batchData'

// 批次号下拉与详情均由批次单源派生，勿在页内硬编码
const batches = batchNoList

const form = reactive({ batchNo: '', items: ['农事记录', '农残检测报告'] })

const allItems = ['农事记录', '环境数据快照', '农资使用记录', '农残检测报告', '地块/产地信息', '采收信息']

const batchDetail = computed(() => {
  const b = getBatchByCode(form.batchNo)
  return b ? { parcel: b.parcel, crop: b.crop, date: b.date } : {}
})

const save = () => {
  if (!form.batchNo) {
    ElMessage.warning('请先选择批次')
    return
  }
  ElMessage.success('溯源信息配置已保存')
}
</script>

<style scoped>
.item-list { display: flex; flex-direction: column; gap: 10px; }
.item-list :deep(.el-checkbox) { margin-right: 0; width: 100%; }
.tips { color: #909399; font-size: 13px; line-height: 1.7; margin-bottom: 16px; }
.tips a { color: #10B981; }
</style>