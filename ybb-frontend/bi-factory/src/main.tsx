import {createRoot} from 'react-dom/client';
import App from './App.tsx';
import './index.css';
import { loadFactoryName } from './config/brand';

loadFactoryName();

// 「生产数据分析」菜单页：打开直接是生产运营 BI
createRoot(document.getElementById('root')!).render(<App fixedView="bi" />);
