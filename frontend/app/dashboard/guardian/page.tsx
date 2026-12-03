import { RoleGuard } from "@/components/auth/RoleGuard";
import { GuardianDashboard } from "@/components/features/GuardianDashboard";

export default function GuardianDashboardPage() {
  return (
    <RoleGuard requiredRole="supervisor">
      <GuardianDashboard />
    </RoleGuard>
  );
}
