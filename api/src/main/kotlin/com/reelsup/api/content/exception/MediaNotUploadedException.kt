package com.reelsup.api.content.exception

import com.reelsup.common.exception.BusinessException
import com.reelsup.common.exception.ErrorCode

class MediaNotUploadedException(
    contentId: Long,
) : BusinessException(ErrorCode.MEDIA_NOT_UPLOADED, "업로드가 완료되지 않은 미디어가 있습니다: contentId=$contentId")
