/** 댓글 (duri-api CommentDto.CommentResponse) */
export interface EventComment {
  id: number;
  authorId: number;
  mine: boolean;
  content: string;
  /** UTC ISO */
  createdAt: string;
  edited: boolean;
}

/** 내용 최대 길이 (duri-api CommentDto.CONTENT_MAX) */
export const COMMENT_MAX = 1000;
