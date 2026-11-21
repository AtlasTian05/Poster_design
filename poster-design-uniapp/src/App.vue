<script>export default {onLaunch(){},onShow(){},onHide(){}}</script>
<style>
page{--bg:#f3f0e8;--surface:#fcfaf5;--ink:#23251f;--muted:#66685d;--accent:#a63824;--accent-hover:#862b1b;--line:#d3d0c5;--soft:#eee4d9;--success:#356448;--danger:#9b3030;--on-accent:#fcfaf5;color-scheme:light;background:var(--bg);color:var(--ink);font-family:-apple-system,'Microsoft YaHei',sans-serif;font-size:28rpx}view,text,input,textarea,button{box-sizing:border-box}page button:after{border:0}button{font-size:28rpx;line-height:1.4;border-radius:6rpx;padding:24rpx;background:var(--surface);color:var(--ink);margin:0}button.primary{background:var(--accent);color:var(--surface)}button[disabled]{opacity:.5}input,textarea{font-size:28rpx;border:1rpx solid var(--line);padding:24rpx;border-radius:6rpx;background:var(--surface);width:100%;height:auto;min-height:88rpx}textarea{height:250rpx}.page{padding:36rpx 32rpx 60rpx}.eyebrow{font-size:24rpx;letter-spacing:3rpx;color:var(--muted)}.title{font-size:48rpx;font-weight:700;line-height:1.4;margin:16rpx 0 18rpx}.muted{color:var(--muted);font-size:26rpx;line-height:1.8}.panel{background:var(--surface);border:1rpx solid var(--line);border-radius:6rpx;padding:28rpx}.field{margin:28rpx 0}.label{display:block;font-size:26rpx;margin-bottom:14rpx}.state{font-size:24rpx;color:var(--muted);padding:70rpx 20rpx;text-align:center}.badge{display:inline-block;font-size:24rpx;background:var(--soft);color:var(--accent);border-radius:8rpx;padding:9rpx 16rpx}.link{color:var(--accent);font-size:25rpx}.row{display:flex;align-items:center;justify-content:space-between;gap:20rpx}.gap{margin-top:26rpx}.section-title{font-size:34rpx;font-weight:600;margin:35rpx 0 25rpx}

button:focus-visible,input:focus-visible,textarea:focus-visible{outline:3rpx solid var(--accent);outline-offset:4rpx}
input::placeholder,textarea::placeholder{color:var(--muted);opacity:1}
.section-title{font-weight:700}.badge{font-size:24rpx;border-radius:3rpx}

/* #ifdef H5 */
.uni-input-placeholder,.uni-textarea-placeholder{color:var(--muted)!important}
/* #endif */
</style>
