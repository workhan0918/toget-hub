import { Component, ErrorInfo, ReactNode } from 'react';
import ErrorPage from '@/pages/ErrorPage';

interface Props {
  children: ReactNode;
}

interface State {
  hasError: boolean;
}

export default class AppErrorBoundary extends Component<Props, State> {
  state: State = { hasError: false };

  static getDerivedStateFromError(): State {
    return { hasError: true };
  }

  componentDidCatch(error: Error, errorInfo: ErrorInfo) {
    console.error('Uncaught page error', error, errorInfo);
  }

  render() {
    if (this.state.hasError) return <ErrorPage code={500} />;
    return this.props.children;
  }
}
