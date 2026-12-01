interface EmptyStateProps {
  message: string;
}

/** 빈 목록 안내 */
const EmptyState = ({ message }: EmptyStateProps) => <p className="rounded-card border border-line px-4 py-6 text-center text-sm text-muted">{message}</p>;

export default EmptyState;
