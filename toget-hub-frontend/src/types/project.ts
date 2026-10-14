export interface ProjectDetail {
  id: number;
  workspaceId: number;
  name: string;
  description: string | null;
  ownerId: number;
  ownerName: string;
  createdAt: string;
  updatedAt: string;
}

export interface ProjectMember {
  userId: number;
  name: string;
  role: 'OWNER' | 'MEMBER';
  joinedAt: string;
}

export interface WorkspaceMember {
  userId: number;
  name: string;
  email: string;
  role: 'OWNER' | 'MEMBER';
  joinedAt: string;
}

export interface WorkspaceDetailPayload {
  workspace: {
    id: number;
    name: string;
    description: string | null;
    ownerId: number;
    ownerName: string;
    createdAt: string;
    updatedAt: string;
  };
  members: WorkspaceMember[];
}

export interface ProjectStatus {
  id: number;
  name: string;
  colorCode: string;
  systemDefault: boolean;
  position: number;
}

export interface ProjectTask {
  id: number;
  sequence?: number;
  projectId: number;
  creatorId: number;
  assigneeId: number | null;
  title: string;
  description: string | null;
  statusId: number;
  dueDate: string | null;
  position: number;
  labels?: TaskLabel[];
  commentCount?: number;
}

export type LabelColor = 'RED' | 'ORANGE' | 'YELLOW' | 'GREEN' | 'BLUE' | 'PURPLE' | 'PINK' | 'GRAY';

export interface TaskLabel {
  id: number;
  name: string;
  color: LabelColor;
  colorHex: string;
}

export interface ProjectLabel extends TaskLabel {
  projectId: number;
  createdAt?: string;
}

export interface TaskComment {
  id: number;
  parentId: number | null;
  content: string;
  authorId: number;
  author: string;
  deleted: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface TaskDetail extends ProjectTask {
  comments: TaskComment[];
}

export interface ProjectDashboard {
  totalTasks: number;
  doneTasks: number;
  progressRate: number;
  statusStats: Record<string, number>;
  assigneeStats: Array<{
    assigneeId: number | null;
    assigneeName: string;
    taskCount: number;
  }>;
  dueSoonTasks: Array<{
    taskId: number;
    title: string;
    dueDate: string;
  }>;
}
