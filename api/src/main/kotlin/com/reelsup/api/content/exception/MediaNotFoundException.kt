package com.reelsup.api.content.exception

import com.reelsup.common.exception.BusinessException
import com.reelsup.common.exception.ErrorCode

class MediaNotFoundException(
    mediaId: Long,
) : BusinessException(ErrorCode.MEDIA_NOT_FOUND, "미디어를 찾을 수 없습니다: $mediaId")
