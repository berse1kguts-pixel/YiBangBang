<script>
export default {
  onLaunch: function () {
    console.log('App Launch')
  },
  onShow: function () {
    console.log('App Show')
  },
  onHide: function () {
    console.log('App Hide')
  },
}
</script>

<style>
/* 每个页面公共css */

/* 彻底隐藏 Edge / IE 浏览器自带的原生密码显隐与清除按钮，避免与自定义眼睛按钮重复 */
input::-ms-reveal,
input::-ms-clear,
.uni-input-input::-ms-reveal,
.uni-input-input::-ms-clear {
  display: none !important;
  width: 0 !important;
  height: 0 !important;
}
</style>
