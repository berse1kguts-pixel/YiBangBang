<template>
  <view v-if="visible" class="dark-modal-mask" @tap.self="handleMaskClick">
    <view class="dark-modal-box">
      <!-- 头部 -->
      <view class="modal-header">
        <view class="header-left">
          <text class="modal-icon" v-if="icon">{{ icon }}</text>
          <text class="modal-title">{{ title }}</text>
        </view>
        <view class="close-btn" @tap.stop="handleClose">
          <text class="close-x">✕</text>
        </view>
      </view>

      <!-- 内容区 -->
      <view class="modal-body">
        <text v-if="content" class="modal-text">{{ content }}</text>

        <!-- 可选：输入框 -->
        <view v-if="isInput" class="input-wrap">
          <input
            class="modal-input"
            :type="inputType"
            :placeholder="placeholder"
            placeholder-class="input-placeholder"
            :focus="visible"
            v-model="internalVal"
            @input="handleInput"
            @confirm="handleConfirm"
          />
          <text
            v-if="internalVal"
            class="clear-icon"
            @tap.stop="handleClear"
          >✕</text>
        </view>

        <!-- 可选：快捷号码展示行 -->
        <view v-if="shortcuts && shortcuts.length > 0" class="shortcuts-row">
          <text class="sc-label">快捷填入：</text>
          <view class="sc-tags">
            <text
              v-for="(sc, idx) in shortcuts"
              :key="idx"
              class="sc-pill"
              @tap="handleSelectShortcut(sc)"
            >{{ typeof sc === 'object' ? sc.label : sc }}</text>
          </view>
        </view>

        <!-- 自定义插槽内容 -->
        <slot />
      </view>

      <!-- 底部按钮 -->
      <view class="modal-footer">
        <button v-if="showCancel" class="modal-btn cancel" @tap="handleCancel">{{ cancelText }}</button>
        <button class="modal-btn confirm" @tap="handleConfirm">{{ confirmText }}</button>
      </view>
    </view>
  </view>
</template>

<script>
export default {
  name: 'DarkModal',
  props: {
    // 弹窗可见性
    visible: {
      type: Boolean,
      default: false
    },
    // 标题
    title: {
      type: String,
      default: '系统提示'
    },
    // 图标 emoji（为空则不显示）
    icon: {
      type: String,
      default: ''
    },
    // 内容文本（可选，如果使用slot则可不传）
    content: {
      type: String,
      default: ''
    },
    // 是否显示取消按钮
    showCancel: {
      type: Boolean,
      default: true
    },
    // 取消按钮文本
    cancelText: {
      type: String,
      default: '取消'
    },
    // 确认按钮文本
    confirmText: {
      type: String,
      default: '确定'
    },
    // 是否显示输入框
    isInput: {
      type: Boolean,
      default: false
    },
    // 输入框类型（text / password / number 等）
    inputType: {
      type: String,
      default: 'text'
    },
    // 输入框占位文本
    placeholder: {
      type: String,
      default: '请输入内容'
    },
    // 输入框初始值
    inputValue: {
      type: String,
      default: ''
    },
    // 快捷输入标签列表（可选）
    shortcuts: {
      type: Array,
      default: () => []
    }
  },
  data() {
    return {
      internalVal: this.inputValue
    }
  },
  watch: {
    inputValue(val) {
      this.internalVal = val
    },
    visible(val) {
      if (val) {
        this.internalVal = this.inputValue
      }
    }
  },
  methods: {
    // 关闭：同时兼容 @close / @cancel / v-model:visible 三种写法
    handleClose() {
      this.$emit('close')
      this.$emit('cancel')
      this.$emit('update:visible', false)
    },
    handleMaskClick() {
      this.handleClose()
    },
    handleCancel() {
      this.$emit('cancel')
      this.$emit('close')
      this.$emit('update:visible', false)
    },
    handleConfirm() {
      this.$emit('confirm', this.internalVal)
      this.$emit('update:visible', false)
    },
    handleInput() {
      this.$emit('update:inputValue', this.internalVal)
      this.$emit('input', this.internalVal)
    },
    handleClear() {
      this.internalVal = ''
      this.$emit('update:inputValue', '')
      this.$emit('input', '')
    },
    handleSelectShortcut(sc) {
      this.internalVal = typeof sc === 'object' ? sc.value : sc
      this.$emit('update:inputValue', this.internalVal)
      this.$emit('input', this.internalVal)
    }
  }
}
</script>

<style lang="scss" scoped>
/* 浅色高对比弹窗：纯色平涂 + 实线边框（低端平板友好，无渐变/无模糊） */
.dark-modal-mask {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(27, 33, 41, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 9999;
  padding: 30rpx;
  box-sizing: border-box;
}

.dark-modal-box {
  width: 100%;
  max-width: 460px;
  background: #FFFFFF;
  border: 3rpx solid #DDE3EA;
  border-radius: 24rpx;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  animation: modalPop 0.2s cubic-bezier(0.16, 1, 0.3, 1);
}

@media screen and (min-width: 768px) {
  .dark-modal-box {
    max-width: 640px;
  }
}

@keyframes modalPop {
  0% {
    transform: scale(0.92);
    opacity: 0;
  }
  100% {
    transform: scale(1);
    opacity: 1;
  }
}

.modal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 24rpx 28rpx 16rpx;
  border-bottom: 3rpx solid #DDE3EA;

  .header-left {
    display: flex;
    align-items: center;
    gap: 12rpx;

    .modal-icon {
      font-size: 32rpx;
    }

    .modal-title {
      font-size: 28rpx;
      font-weight: 800;
      color: #1B2129;
      letter-spacing: 0.5rpx;
    }
  }

  .close-btn {
    width: 60rpx;
    height: 60rpx;
    border-radius: 50%;
    background: #EEF1F5;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    flex-shrink: 0;

    &:active {
      background: #DDE3EA;
      transform: scale(0.92);
    }

    .close-x {
      font-size: 28rpx;
      font-weight: 700;
      color: #56616F;
      line-height: 1;
    }
  }
}

.modal-body {
  padding: 28rpx;
  display: flex;
  flex-direction: column;
  gap: 20rpx;

  .modal-text {
    font-size: 24rpx;
    color: #1B2129;
    line-height: 1.6;
    white-space: pre-wrap;
    word-break: break-all;
  }
}

.input-wrap {
  position: relative;
  display: flex;
  align-items: center;

  .modal-input {
    width: 100%;
    height: 80rpx;
    background: #FFFFFF;
    border: 3rpx solid #2148E0;
    border-radius: 12rpx;
    padding: 0 60rpx 0 20rpx;
    color: #1B2129;
    font-size: 28rpx;
    font-family: monospace;
    box-sizing: border-box;
    line-height: normal;
    outline: none;
  }

  .input-placeholder {
    color: #56616F;
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
  }

  .clear-icon {
    position: absolute;
    right: 20rpx;
    font-size: 36rpx;
    color: #56616F;
    cursor: pointer;
    padding: 8rpx;
  }
}

.shortcuts-row {
  display: flex;
  align-items: center;
  gap: 12rpx;
  flex-wrap: wrap;

  .sc-label {
    font-size: 20rpx;
    color: #56616F;
    font-weight: 500;
  }

  .sc-tags {
    display: flex;
    gap: 10rpx;
    flex-wrap: wrap;

    .sc-pill {
      font-size: 20rpx;
      font-family: monospace;
      color: #2148E0;
      background: #EEF1F5;
      border: 3rpx solid #DDE3EA;
      padding: 4rpx 12rpx;
      border-radius: 8rpx;
      font-weight: 700;
      cursor: pointer;

      &:active {
        background: #DDE3EA;
      }
    }
  }
}

.modal-footer {
  display: flex;
  gap: 16rpx;
  padding: 16rpx 28rpx 28rpx;

  .modal-btn {
    flex: 1;
    height: 76rpx;
    border-radius: 12rpx;
    font-size: 26rpx;
    font-weight: 700;
    display: flex;
    align-items: center;
    justify-content: center;
    border: none;
    line-height: normal;
    padding: 0;

    &.cancel {
      background: #FFFFFF;
      color: #1B2129;
      border: 3rpx solid #DDE3EA;

      &:active {
        background: #EEF1F5;
      }
    }

    &.confirm {
      background: #2148E0;
      color: #FFFFFF;

      &:active {
        transform: scale(0.98);
        opacity: 0.9;
      }
    }
  }
}
</style>
