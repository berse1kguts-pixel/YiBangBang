import { createRoot } from 'react-dom/client';
import App from './App.tsx';
import './index.css';
import { loadFactoryName } from './config/brand';

loadFactoryName();

// 「生产经营报表」菜单页：打开直接是经营报表中心
createRoot(document.getElementById('root')!).render(<App fixedView="reports" />);
