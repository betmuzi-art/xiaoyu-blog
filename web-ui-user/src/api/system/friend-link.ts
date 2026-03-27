import { post } from '@/utils/request';

export interface FriendLinkApplicationSubmitPayload {
  siteName: string;
  siteUrl: string;
  siteLogo?: string;
  siteDescription: string;
  contactName?: string;
  contactEmail: string;
  rssUrl?: string;
  tags?: string;
  remark?: string;
}

export function submitFriendLinkApplication(data: FriendLinkApplicationSubmitPayload) {
  return post<number>('/friend-links/applications', data);
}
