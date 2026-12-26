export const imageAccept = 'image/png,image/jpeg,image/jpg,.png,.jpg,.jpeg'
export const imageUploadNotice = '请选择不超过 8 MB 的 PNG、JPG 或 JPEG 图片'

export function canUploadImage(file) {
  return file.size <= 8 * 1024 * 1024 && (
    ['image/png', 'image/jpeg', 'image/jpg'].includes(file.type) || /\.(png|jpe?g)$/i.test(file.name)
  )
}
