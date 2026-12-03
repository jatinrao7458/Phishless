import { RoleGuard } from "@/components/auth/RoleGuard";
import { MemberDashboard } from "@/components/features/MemberDashboard";

export default function MemberDashboardPage() {
  return (
    <RoleGuard requiredRole="member">
      <MemberDashboard />
    </RoleGuard>
  );
}
