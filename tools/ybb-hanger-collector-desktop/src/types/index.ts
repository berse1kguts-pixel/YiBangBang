export interface MesCloudConfig {
  serverBaseUrl: string;
  apiUrl: string;
  clientId: string;
  clientSecret: string;
  tenantId: number | string;
  factoryCode: string;
  batchSize: number;
}

export interface JackConfig {
  host: string;
  port: number;
  database: string;
  user: string;
  password?: string;
  table: string;
}

export interface ApiHangerConfig {
  baseUrl: string;
  dataEndpoint: string;
  username?: string;
  password?: string;
}

export interface HangerDeviceNode {
  id: string;
  lineName: string;
  brand: 'JACK' | 'SUNRISE' | 'TGT' | 'MOCK';
  enabled: boolean;
  status: 'online' | 'paused' | 'error';
  lastId: string;
  pushedCount: number;
  jack: JackConfig;
  api: ApiHangerConfig;
}

export interface AppConfig {
  pollIntervalSeconds: number;
  mesCloud: MesCloudConfig;
  devices: HangerDeviceNode[];
}

export interface HangerProductionRecord {
  id?: string;
  lineName?: string;
  brand?: string;
  sourceRecordId: string;
  moCode: string;
  styleCode: string;
  colorName: string;
  sizeName: string;
  workOrderCode: string;
  bundleCode: string;
  hangerNo: string;
  stationCode: string;
  stationName: string;
  employeeCode: string;
  employeeName: string;
  procedureCode: string;
  procedureName: string;
  quantity: number;
  standardPrice: number;
  recordTime: string;
}

export interface SyncStatus {
  isRunning: boolean;
  totalPushed: number;
  activeDevices: number;
  totalDevices: number;
  offlineQueueCount: number;
  latencyMs: number;
  lastSyncAt: string;
}

export interface LogEntry {
  id: string;
  time: string;
  level: 'INFO' | 'WARN' | 'ERROR' | 'SUCCESS';
  message: string;
}
