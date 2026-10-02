import { useParams } from 'react-router-dom';

export default function ProjectPage() {
  const { projectId } = useParams();

  return (
    <div className="p-6">
      <h1 className="text-2xl font-bold">프로젝트 상세 (ID: {projectId})</h1>
      <p className="mt-2 text-gray-600">프로젝트 정보 및 태스크 보드 링크가 표시됩니다.</p>
    </div>
  );
}
