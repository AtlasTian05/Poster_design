<script>export default {onLaunch(){},onShow(){},onHide(){}}</script>
<style>
page{
 --bg:#f4f6f9;--surface:#fff;--ink:#151e2b;--muted:#526174;
 --accent:#2355c5;--accent-hover:#183f9b;--line:#d9e0e9;--soft:#eaf0fa;
 --success:#24624b;--danger:#9b3030;--on-accent:#fff;
 color-scheme:light;background:var(--bg);color:var(--ink);
 font-family:-apple-system,'PingFang SC','Microsoft YaHei',sans-serif;font-size:28rpx
}
view,text,input,textarea,button{box-sizing:border-box}page button:after{border:0}button{font-size:28rpx;line-height:1.4;border-radius:12rpx;padding:24rpx;background:var(--surface);color:var(--ink);margin:0}button.primary{background:var(--accent);color:var(--surface)}button[disabled]{opacity:.5}input,textarea{font-size:28rpx;border:1rpx solid var(--line);padding:24rpx;border-radius:12rpx;background:var(--surface);width:100%;height:auto;min-height:88rpx}textarea{height:250rpx}.page{padding:36rpx 32rpx 60rpx}.eyebrow{font-size:24rpx;letter-spacing:3rpx;color:var(--muted)}.title{font-size:48rpx;font-weight:700;line-height:1.4;margin:16rpx 0 18rpx}.muted{color:var(--muted);font-size:26rpx;line-height:1.8}.panel{background:var(--surface);border:1rpx solid var(--line);border-radius:14rpx;padding:28rpx}.field{margin:28rpx 0}.label{display:block;font-size:26rpx;margin-bottom:14rpx}.state{font-size:24rpx;color:var(--muted);padding:70rpx 20rpx;text-align:center}.badge{display:inline-block;font-size:24rpx;background:var(--soft);color:var(--accent);border-radius:8rpx;padding:9rpx 16rpx}.link{color:var(--accent);font-size:25rpx}.row{display:flex;align-items:center;justify-content:space-between;gap:20rpx}.gap{margin-top:26rpx}.section-title{font-size:34rpx;font-weight:600;margin:35rpx 0 25rpx}

button:focus-visible,input:focus-visible,textarea:focus-visible{outline:3rpx solid var(--accent);outline-offset:4rpx}
input::placeholder,textarea::placeholder{color:var(--muted);opacity:1}
.section-title{font-weight:700}.badge{font-size:24rpx;border-radius:8rpx}

/* #ifdef H5 */
.uni-input-placeholder,.uni-textarea-placeholder{color:var(--muted)!important}
/* #endif */
</style>
<style>
.discovery-search{display:flex;gap:12rpx}.discovery-search input{flex:1;min-width:0}.discovery-search button{flex-shrink:0}.filter-toggle{font-size:25rpx;padding:18rpx}.art-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:30rpx 20rpx}.art-card{min-width:0;padding-bottom:20rpx;border:1rpx solid var(--line);border-radius:14rpx;overflow:hidden;background:var(--surface)}.art-cover{aspect-ratio:3/4}.art-title{font-size:29rpx;font-weight:600;line-height:1.6;margin:18rpx 16rpx 10rpx;overflow-wrap:anywhere}.art-award{font-size:24rpx;color:var(--accent);margin:10rpx 16rpx 0;line-height:1.6}
</style>
