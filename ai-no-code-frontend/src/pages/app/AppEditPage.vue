<template>
  <div id="appEditPage">
    <div class="page-header">
      <h1>编辑应用信息</h1>
    </div>

    <div class="edit-container">
      <a-card title="基本信息" :loading="loading">
        <a-form
          :model="formData"
          :rules="rules"
          layout="vertical"
          @finish="handleSubmit"
          ref="formRef"
        >
          <a-form-item label="应用名称" name="appName">
            <a-input
              v-model:value="formData.appName"
              placeholder="请输入应用名称"
              :maxlength="50"
              show-count
            />
          </a-form-item>

          <a-form-item
            v-if="isAdmin"
            label="应用封面"
            name="cover"
            extra="支持上传图片，建议尺寸：400x300"
          >
            <div class="cover-upload-wrapper">
              <a-upload
                name="cover"
                :show-upload-list="false"
                :before-upload="beforeUpload"
                :custom-request="customUpload"
                class="cover-uploader"
              >
                <div v-if="!formData.cover" class="upload-placeholder">
                  <div class="upload-icon">
                    <CloudUploadOutlined />
                  </div>
                  <div class="upload-text">点击上传封面</div>
                  <div class="upload-hint">建议尺寸：400x300</div>
                </div>
                <div v-else class="cover-preview-container">
                  <img :src="formData.cover" class="cover-preview-image" />
                  <div class="cover-overlay">
                    <div class="cover-actions">
                      <a-button type="text" size="small" @click="removeCover" danger>
                        <DeleteOutlined />
                      </a-button>
                    </div>
                  </div>
                </div>
              </a-upload>
            </div>
          </a-form-item>

          <a-form-item v-if="isAdmin" label="优先级" name="priority" extra="设置为99表示精选应用">
            <a-input-number
              v-model:value="formData.priority"
              :min="0"
              :max="99"
              style="width: 200px"
            />
          </a-form-item>

          <a-form-item v-if="isAdmin || isOwner" label="公开状态" name="isPublic">
            <a-switch
              v-model:checked="formData.isPublic"
              checked-children="私有"
              un-checked-children="公开"
            />
            <div class="form-tip">公开的应用可以被其他用户查看和使用</div>
          </a-form-item>

          <a-form-item label="初始提示词" name="initPrompt">
            <a-textarea
              v-model:value="formData.initPrompt"
              placeholder="请输入初始提示词"
              :rows="4"
              :maxlength="1000"
              show-count
              disabled
            />
            <div class="form-tip">初始提示词不可修改</div>
          </a-form-item>

          <a-form-item label="生成类型" name="codeGenType">
            <a-input
              :value="formatCodeGenType(formData.codeGenType)"
              placeholder="生成类型"
              disabled
            />
            <div class="form-tip">生成类型不可修改</div>
          </a-form-item>

          <a-form-item v-if="formData.deployKey" label="部署密钥" name="deployKey">
            <a-input v-model:value="formData.deployKey" placeholder="部署密钥" disabled />
            <div class="form-tip">部署密钥不可修改</div>
          </a-form-item>

          <a-form-item>
            <a-space>
              <a-button type="primary" html-type="submit" :loading="submitting">
                保存修改
              </a-button>
              <a-button @click="resetForm">重置</a-button>
              <a-button type="link" @click="goToChat">进入对话</a-button>

              <a-button
                v-if="appInfo?.isTeam"
                type="link"
                @click="goToTeamManagement"
              >
                团队管理
              </a-button>
              <a-popconfirm
                title="确定要将此应用转换为团队应用吗？"
                description="转换后可以邀请其他用户加入团队，但此操作不可撤销。"
                @confirm="convertToTeamApp"
                ok-text="确定"
                cancel-text="取消"
              >
                <a-button
                  v-if="!appInfo?.isTeam && isOwner"
                  type="primary"
                  size="small"
                  :loading="converting"
                >
                  变为团队应用
                </a-button>
              </a-popconfirm>
            </a-space>
          </a-form-item>
        </a-form>
      </a-card>

      <!-- 应用信息展示 -->
      <a-card title="应用信息" style="margin-top: 24px">
        <a-descriptions :column="2" bordered>
          <a-descriptions-item label="应用ID">
            {{ appInfo?.id }}
          </a-descriptions-item>
          <a-descriptions-item label="创建时间">
            {{ formatTime(appInfo?.createTime) }}
          </a-descriptions-item>
          <a-descriptions-item label="更新时间">
            {{ formatTime(appInfo?.updateTime) }}
          </a-descriptions-item>
          <a-descriptions-item label="部署时间">
            {{ appInfo?.deployedTime ? formatTime(appInfo.deployedTime) : '未部署' }}
          </a-descriptions-item>
          <a-descriptions-item label="访问链接">
            <a-button v-if="appInfo?.deployKey" type="link" @click="openPreview" size="small">
              查看预览
            </a-button>
            <span v-else>未部署</span>
          </a-descriptions-item>
          <a-descriptions-item label="公开状态">
            <a-tag :color="appInfo?.isPublic ? 'green' : 'orange'">
              {{ appInfo?.isPublic ? '公开' : '私有' }}
            </a-tag>
          </a-descriptions-item>
        </a-descriptions>
      </a-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message, Upload } from 'ant-design-vue'
import { useLoginUserStore } from '../../stores/loginUser'
import { getAppById, updateApp, updateMyApp } from '../../api/appController'
import { createAppTeam } from '../../api/appUserController'
import { formatCodeGenType } from '../../utils/codeGenTypes'
import { formatTime } from '../../utils/time'
import { getStaticPreviewUrl } from '../../config/env'
import { uploadImage, deleteImage } from '../../api/fileUploadController'
import type { FormInstance } from 'ant-design-vue'
import {
  CloudUploadOutlined,
  DeleteOutlined
} from '@ant-design/icons-vue'

const route = useRoute()
const router = useRouter()
const loginUserStore = useLoginUserStore()

// 应用信息
const appInfo = ref<API.AppVO>()
const loading = ref(false)
const submitting = ref(false)
const converting = ref(false)
const formRef = ref<FormInstance>()

// 表单数据
const formData = reactive({
  appName: '',
  cover: '',
  priority: 0,
  isPublic: false,
  initPrompt: '',
  codeGenType: '',
  deployKey: '',
})

// 是否为管理员
const isAdmin = computed(() => {
  return loginUserStore.loginUser.userRole === 'admin'
})

// 是否为创建者
const isOwner = computed(() => {
  return appInfo.value?.userId === loginUserStore.loginUser.id
})

// 表单验证规则
const rules = {
  appName: [
    { required: true, message: '请输入应用名称', trigger: 'blur' },
    { min: 1, max: 50, message: '应用名称长度在1-50个字符', trigger: 'blur' },
  ],
  cover: [{ type: 'url', message: '请输入有效的URL', trigger: 'blur' }],
  priority: [{ type: 'number', min: 0, max: 99, message: '优先级范围0-99', trigger: 'blur' }],
}

// 获取应用信息
const fetchAppInfo = async () => {
  const id = route.params.id as string
  if (!id) {
    message.error('应用ID不存在')
    router.push('/')
    return
  }

  loading.value = true
  try {
    const res = await getAppById({ appId: id  })
    if (res.data.code === 0 && res.data.data) {
      const current = res.data.data
      appInfo.value = current

      // 检查权限
      if (!isAdmin.value && current.userId !== loginUserStore.loginUser.id) {
        message.error('您没有权限编辑此应用')
        router.push('/')
        return
      }

      // 填充表单数据
      formData.appName = current.appName || ''
      formData.cover = current.cover || ''
      formData.priority = current.priority || 0
      formData.isPublic = Boolean(current.isPublic)
      formData.initPrompt = current.initPrompt || ''
      formData.codeGenType = current.codeGenType || ''
      formData.deployKey = current.deployKey || ''
    } else {
      message.error('获取应用信息失败')
      router.push('/')
    }
  } catch (error) {
    console.error('获取应用信息失败：', error)
    message.error('获取应用信息失败')
    router.push('/')
  } finally {
    loading.value = false
  }
}

// 提交表单
const handleSubmit = async () => {
  if (!appInfo.value?.id) return

  submitting.value = true
  try {
    let res
    if (isAdmin.value) {
      // 管理员可以修改更多字段
      res = await updateApp({
        id: appInfo.value.id,
        appName: formData.appName,
        cover: formData.cover,
        priority: formData.priority,
        isPublic: formData.isPublic ? 1 : 0,
      })
    } else if (isOwner.value) {
      // 应用创建者可以修改应用名称和公开状态
      res = await updateMyApp({
        id: appInfo.value.id,
        appName: formData.appName,
        isPublic: formData.isPublic ? 1 : 0,
      })
    } else {
      // 普通用户只能修改应用名称
      res = await updateMyApp({
        id: appInfo.value.id,
        appName: formData.appName,
      })
    }

    if (res.data.code === 0) {
      message.success('修改成功')
      // 重新获取应用信息
      await fetchAppInfo()
    } else {
      message.error('修改失败：' + res.data.message)
    }
  } catch (error) {
    console.error('修改失败：', error)
    message.error('修改失败')
  } finally {
    submitting.value = false
  }
}

// 重置表单
const resetForm = () => {
  if (appInfo.value) {
    formData.appName = appInfo.value.appName || ''
    formData.cover = appInfo.value.cover || ''
    formData.priority = appInfo.value.priority || 0
    formData.isPublic = Boolean(appInfo.value.isPublic)
  }
  formRef.value?.clearValidate()
}

// 进入对话页面
const goToChat = () => {
  if (appInfo.value?.id) {
    router.push(`/app/chat/${appInfo.value.id}`)
  }
}

// 进入团队管理页面
const goToTeamManagement = () => {
  if (appInfo.value?.id) {
    router.push(`/app/detail/${appInfo.value.id}`)
  }
}

// 转换为团队应用
const convertToTeamApp = async () => {
  if (!appInfo.value?.id) return

  converting.value = true
  try {
    const res = await createAppTeam({
      appId: appInfo.value.id,
      userId: loginUserStore.loginUser.id,
    })
    if (res.data.code === 0) {
      message.success('应用已成功转换为团队应用')
      await fetchAppInfo()
    } else {
      message.error('转换失败：' + (res.data.message || '未知错误'))
    }
  } catch (error) {
    console.error('转换失败：', error)
    message.error('转换失败，请重试')
  } finally {
    converting.value = false
  }
}

// 打开预览
const openPreview = () => {
  if (appInfo.value?.codeGenType && appInfo.value?.id) {
    const url = getStaticPreviewUrl(appInfo.value.codeGenType, String(appInfo.value.id))
    window.open(url, '_blank')
  }
}

// 上传封面前的验证
const beforeUpload = (file: File) => {
  const isImage = file.type.startsWith('image/')
  if (!isImage) {
    message.error('请选择图片文件!')
  }
  const isLt2M = file.size / 1024 / 1024 < 2
  if (!isLt2M) {
    message.error('图片大小不能超过2MB!')
  }
  return isImage && isLt2M
}

// 自定义上传方法
const customUpload = async (options: any) => {
  const { file, onSuccess, onError } = options

  try {
    const newFormData = new FormData()
    newFormData.append('file', file)

    const response = await uploadImage(newFormData)

    if (response.data.code === 0 && response.data.data) {
      // 上传成功后更新封面URL
      formData.cover = response.data.data
      onSuccess(response)
      message.success('封面上传成功')
    } else {
      onError(new Error(response.data.message || '上传失败'))
      message.error(response.data.message || '上传失败')
    }
  } catch (error) {
    onError(error)
    message.error('上传失败，请重试')
  }
}

// 删除封面
const removeCover = async () => {
  try {
    // 如果当前封面URL存在且不是默认封面，则调用删除接口
    if (formData.cover && !formData.cover.includes('default')) {
      const params = { imageUrl: formData.cover }
      await deleteImage(params)
      message.success('封面删除成功')
    }

    // 清空封面URL
    formData.cover = ''
  } catch (error) {
    console.error('删除封面失败:', error)
    message.error('删除封面失败，请重试')
  }
}

// 页面加载时获取应用信息
onMounted(() => {
  fetchAppInfo()
})
</script>

<style scoped>
#appEditPage {
  padding: 24px;
  max-width: 1000px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 24px;
}

.page-header h1 {
  margin: 0;
  font-size: 24px;
  font-weight: 600;
}

.edit-container {
  border-radius: 8px;
}

.cover-upload-wrapper {
  width: 100%;
}

.cover-uploader {
  display: block;
  width: 100%;
}

.cover-uploader :deep(.ant-upload) {
  width: 100%;
  display: block;
}

.upload-placeholder {
  width: 100%;
  height: 150px;
  border: 2px dashed #d9d9d9;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s;
}

.upload-placeholder:hover {
  border-color: #1890ff;
  background-color: #f0f8ff;
}

.upload-icon {
  font-size: 24px;
  color: #8c8c8c;
  margin-bottom: 8px;
}

.upload-text {
  font-size: 14px;
  color: #666;
  margin-bottom: 4px;
}

.upload-hint {
  font-size: 12px;
  color: #999;
}

.cover-preview-container {
  position: relative;
  width: 100%;
  max-width: 200px;
  height: 150px;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid #d9d9d9;
}

.cover-preview-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.cover-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.3s;
}

.cover-preview-container:hover .cover-overlay {
  opacity: 1;
}

.cover-actions {
  display: flex;
  gap: 8px;
}

.cover-actions .ant-btn {
  color: white !important;
  background: rgba(255, 255, 255, 0.2) !important;
  border: none !important;
}

.cover-actions .ant-btn:hover {
  background: rgba(255, 255, 255, 0.3) !important;
}

.form-tip {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}

:deep(.ant-card-head) {
  background: #fafafa;
}

:deep(.ant-descriptions-item-label) {
  background: #fafafa;
  font-weight: 500;
}
</style>
