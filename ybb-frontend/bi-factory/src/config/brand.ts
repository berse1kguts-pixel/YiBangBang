/**
 * 工厂名称：优先 /api/tenant/info 返回的真实租户名，失败用默认值。
 */
import { useEffect, useState } from 'react';
import { fetchApi } from '../data/api';

const DEFAULT_NAME = '江西🐂🐎制衣厂';

let currentName = DEFAULT_NAME;
const listeners = new Set<() => void>();

export function getFactoryName(): string {
  return currentName;
}

function setName(name: string) {
  if (name && name !== currentName) {
    currentName = name;
    listeners.forEach((l) => l());
  }
}

export function useFactoryName(): string {
  const [name, setLocal] = useState(currentName);
  useEffect(() => {
    const listener = () => setLocal(getFactoryName());
    listeners.add(listener);
    return () => {
      listeners.delete(listener);
    };
  }, []);
  return name;
}

export function loadFactoryName(): void {
  fetchApi<any>('/tenant/info')
    .then((data) => setName(String(data?.tenantName || '')))
    .catch(() => {
      /* 未登录或接口失败时保留默认名 */
    });
}

/** @deprecated 请用 useFactoryName() / getFactoryName() */
export const FACTORY_NAME = DEFAULT_NAME;
