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

const batches = ['PC-20260505-001', 'PC-20260520-002', 'PC-20260601-003', 'PC-20260515-004']

// 模拟批次详情
const batchMap = {
  'PC-20260505-001': { parcel: '草莓育苗棚', crop: '草莓', date: '2026-05-05' },
  'PC-20260520-002': { parcel: '一号温室大棚', crop: '番茄', date: '2026-05-20' },
  'PC-20260601-003': { parcel: '二号温室大棚', crop: '黄瓜', date: '2026-06-01' },
  'PC-20260515-004': { parcel: '果园地块1号', crop: '柑橘', date: '2026-05-15' }
}

const form = reactive({ batchNo: '', items: ['农事记录', '农残检测报告'] })

const allItems = ['农事记录', '环境数据快照', '农资使用记录', '农残检测报告', '地块/产地信息', '采收信息']

const batchDetail = computed(() => batchMap[form.batchNo] || {})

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