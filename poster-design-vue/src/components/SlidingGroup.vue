<script setup>
import {onMounted,onBeforeUnmount,onUpdated,ref,watch} from 'vue'

const props=defineProps({as:{type:String,default:'div'},selection:{type:[String,Number],default:''}})
const group=ref(null)
const currentSelector='[data-current="true"], [aria-pressed="true"], [aria-current="page"], .selected, .active'
let observer,frame=0,gesture=null

function position(item){
 const root=group.value
 if(!item||!root)return
 const outer=root.getBoundingClientRect()
 const inner=item.getBoundingClientRect()
 root.style.setProperty('--slide-x',`${inner.left-outer.left-root.clientLeft+root.scrollLeft}px`)
 root.style.setProperty('--slide-y',`${inner.top-outer.top-root.clientTop+root.scrollTop}px`)
 root.style.setProperty('--slide-width',`${inner.width}px`)
 root.style.setProperty('--slide-height',`${inner.height}px`)
 if(!root.dataset.hasSelection){
  root.dataset.hasSelection='true'
  // Lay out the first position before enabling movement between items.
  root.firstElementChild.getBoundingClientRect()
  root.dataset.canSlide='true'
 }
}
function measure(){
 const root=group.value
 if(!root)return
 root.dataset.scrollable=String(root.scrollWidth>root.clientWidth+1)
 const current=root.querySelector(currentSelector)
 if(current)position(current)
 else{
  delete root.dataset.hasSelection
  delete root.dataset.canSlide
 }
}
function schedule(){
 cancelAnimationFrame(frame)
 frame=requestAnimationFrame(measure)
}
function follow(event){
 if(event.pointerType!=='mouse'||gesture)return
 const item=event.target.closest('a,button')
 if(item?.parentElement===group.value&&!item.disabled)position(item)
}
function startDrag(event){
 if(!event.isPrimary||event.button!==0||group.value.dataset.scrollable==='true')return
 const item=event.target.closest('a,button')
 if(item?.parentElement===group.value&&!item.disabled)gesture={id:event.pointerId,x:event.clientX,item,moved:false}
}
function moveDrag(event){
 if(gesture?.id!==event.pointerId)return
 if(!gesture.moved&&Math.abs(event.clientX-gesture.x)<7)return
 gesture.moved=true
 const root=group.value
 if(!root.hasPointerCapture(event.pointerId))root.setPointerCapture(event.pointerId)
 const item=document.elementFromPoint(event.clientX,event.clientY)?.closest('a,button')
 if(item?.parentElement===root&&!item.disabled){gesture.item=item;position(item)}
}
function finishDrag(event){
 if(gesture?.id!==event.pointerId)return
 const {moved,item}=gesture
 gesture=null
 if(moved){item.click();schedule()}
}
function cancelDrag(){gesture=null;schedule()}
watch(()=>props.selection,schedule,{flush:'post'})
onMounted(()=>{
 observer=new ResizeObserver(schedule)
 observer.observe(group.value)
 measure()
})
onUpdated(schedule)
onBeforeUnmount(()=>{cancelAnimationFrame(frame);observer?.disconnect()})
</script>

<template>
 <component :is="as" ref="group" class="sliding-group" @pointerover="follow" @pointerdown="startDrag" @pointermove="moveDrag"
   @pointerup="finishDrag" @pointercancel="cancelDrag" @pointerleave="!gesture?.moved&&cancelDrag()" @lostpointercapture.self="cancelDrag" @dragstart.prevent>
  <span class="sliding-indicator" aria-hidden="true"></span>
  <slot />
 </component>
</template>

<style>
.sliding-group{position:relative;isolation:isolate;--slide-inset:0px;--slide-fill:#e5edfb;--slide-ink:#1845a3}
.sliding-group[data-scrollable=false]{touch-action:pan-y;user-select:none}
.sliding-indicator{position:absolute;top:0;left:0;z-index:-1;width:var(--slide-width,0);height:var(--slide-height,0);border:var(--slide-inset) solid transparent;border-radius:calc(8px + var(--slide-inset));background:var(--slide-fill);background-clip:padding-box;opacity:0;pointer-events:none;transform:translate(var(--slide-x,0px),var(--slide-y,0px))}
.sliding-group[data-has-selection]>.sliding-indicator{opacity:1}
.sliding-group[data-can-slide]>.sliding-indicator{transition:transform .23s cubic-bezier(.2,.75,.25,1),width .23s ease,height .23s ease}
.sliding-group.category-tabs>button.active,.sliding-group.admin-nav>a.selected{background:transparent;color:var(--slide-ink)}
.sliding-group.category-tabs>button:hover,.sliding-group.admin-nav>a:hover{color:var(--slide-ink)}
.sliding-group.category-tabs>button,.sliding-group.admin-nav>a{white-space:nowrap}
</style>
