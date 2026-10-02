import { useParams } from 'react-router-dom';

// 간이 Jira의 핵심인 칸반 보드. 컬럼 구조(TODO/IN_PROGRESS/DONE)는
// types/index.ts의 TaskStatus와 동일하게 맞춤.
export default function TaskBoardPage() {
  const { projectId } = useParams();

  return (
    <div className="p-6">
      <h1 className="text-2xl font-bold">태스크 보드 (프로젝트 {projectId})</h1>
      <div className="mt-4 grid grid-cols-3 gap-4">
        <div className="rounded bg-gray-100 p-3">
          <h2 className="font-semibold">TODO</h2>
        </div>
        <div className="rounded bg-gray-100 p-3">
          <h2 className="font-semibold">IN_PROGRESS</h2>
        </div>
        <div className="rounded bg-gray-100 p-3">
          <h2 className="font-semibold">DONE</h2>
        </div>
      </div>
    </div>
  );
}
