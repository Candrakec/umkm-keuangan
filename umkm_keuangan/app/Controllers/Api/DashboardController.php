<?php

namespace App\Controllers\Api;

use App\Models\BusinessModel;
use DateInterval;
use DatePeriod;
use DateTime;

class DashboardController extends BaseApi
{
    private const DAYS_ID = ['Min', 'Sen', 'Sel', 'Rab', 'Kam', 'Jum', 'Sab'];
    private const MONTHS_ID = ['Jan', 'Feb', 'Mar', 'Apr', 'Mei', 'Jun', 'Jul', 'Agu', 'Sep', 'Okt', 'Nov', 'Des'];

    public function index()
    {
        $uid   = $this->userId();
        $db    = db_connect();
        $range = $this->request->getGet('range') ?? '7';

        // Saldo total
        $balance = (float) $db->table('transactions')
            ->select("COALESCE(SUM(CASE WHEN type='income' THEN amount ELSE -amount END),0) AS bal", false)
            ->where('user_id', $uid)->get()->getRow()->bal;

        // Ringkasan bulan ini & bulan lalu
        $thisMonth = $this->monthSum($uid, date('Y-m-01'), date('Y-m-t'));
        $prevStart = date('Y-m-01', strtotime('first day of last month'));
        $prevEnd   = date('Y-m-t', strtotime('last day of last month'));
        $lastMonth = $this->monthSum($uid, $prevStart, $prevEnd);

        $growth = $lastMonth['income'] > 0
            ? round((($thisMonth['income'] - $lastMonth['income']) / $lastMonth['income']) * 100)
            : ($thisMonth['income'] > 0 ? 100 : 0);

        $recent = $db->table('transactions')
            ->select('id, type, category, amount, trx_date, note, DATE_FORMAT(created_at, "%H:%i") AS time', false)
            ->where('user_id', $uid)
            ->orderBy('trx_date', 'DESC')->orderBy('id', 'DESC')
            ->limit(5)->get()->getResultArray();

        $business = (new BusinessModel())->where('user_id', $uid)->first();

        return $this->ok([
            'business_name'  => $business['name'] ?? '-',
            'balance'        => $balance,
            'income_month'   => $thisMonth['income'],
            'expense_month'  => $thisMonth['expense'],
            'growth_percent' => $growth,
            'chart'          => $this->chart($uid, $range),
            'recent'         => $recent,
        ]);
    }

    private function monthSum(int $uid, string $from, string $to): array
    {
        $row = db_connect()->table('transactions')
            ->select("COALESCE(SUM(CASE WHEN type='income' THEN amount END),0) AS inc, COALESCE(SUM(CASE WHEN type='expense' THEN amount END),0) AS exp", false)
            ->where('user_id', $uid)->where('trx_date >=', $from)->where('trx_date <=', $to)
            ->get()->getRow();

        return ['income' => (float) $row->inc, 'expense' => (float) $row->exp];
    }

    /** range: 7 (7 hari), 30 (30 hari), 365 (12 bulan) */
    private function chart(int $uid, string $range): array
    {
        $db      = db_connect();
        $labels  = [];
        $income  = [];
        $expense = [];

        if ($range === '365') {
            $start = new DateTime('first day of this month');
            $start->sub(new DateInterval('P11M'));
            $rows = $db->table('transactions')
                ->select("DATE_FORMAT(trx_date,'%Y-%m') AS k, type, SUM(amount) AS total", false)
                ->where('user_id', $uid)->where('trx_date >=', $start->format('Y-m-d'))
                ->groupBy('k, type')->get()->getResultArray();
            $map = $this->toMap($rows);

            for ($i = 0; $i < 12; $i++) {
                $d         = (clone $start)->add(new DateInterval("P{$i}M"));
                $k         = $d->format('Y-m');
                $labels[]  = self::MONTHS_ID[(int) $d->format('n') - 1];
                $income[]  = $map[$k]['income'] ?? 0;
                $expense[] = $map[$k]['expense'] ?? 0;
            }
        } else {
            $days  = $range === '30' ? 30 : 7;
            $start = new DateTime('today');
            $start->sub(new DateInterval('P' . ($days - 1) . 'D'));
            $rows = $db->table('transactions')
                ->select('trx_date AS k, type, SUM(amount) AS total', false)
                ->where('user_id', $uid)->where('trx_date >=', $start->format('Y-m-d'))
                ->groupBy('trx_date, type')->get()->getResultArray();
            $map = $this->toMap($rows);

            $period = new DatePeriod($start, new DateInterval('P1D'), $days);
            foreach ($period as $d) {
                $k         = $d->format('Y-m-d');
                $labels[]  = $days === 7 ? self::DAYS_ID[(int) $d->format('w')] : $d->format('d/m');
                $income[]  = $map[$k]['income'] ?? 0;
                $expense[] = $map[$k]['expense'] ?? 0;
            }
        }

        return compact('labels', 'income', 'expense');
    }

    private function toMap(array $rows): array
    {
        $map = [];
        foreach ($rows as $r) {
            $map[$r['k']][$r['type']] = (float) $r['total'];
        }

        return $map;
    }
}
