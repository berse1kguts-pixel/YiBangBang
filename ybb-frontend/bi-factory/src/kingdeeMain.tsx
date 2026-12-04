import { createRoot } from 'react-dom/client';
import App from './App.tsx';
import './index.css';
import { loadFactoryName } from './config/brand';

loadFactoryName();

// 「金蝶数据分析」菜单页：打开直接是金蝶业财 BI（保留大屏模式按钮）
createRoot(document.getElementById('root')!).render(<App fixedView="kingdee" />);
