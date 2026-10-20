import AppRouter from '@/routes/AppRouter';
import { ThemeProvider } from '@/components/common/ThemeProvider';

export default function App() {
  return <ThemeProvider><AppRouter /></ThemeProvider>;
}
