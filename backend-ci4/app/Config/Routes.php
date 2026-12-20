<?php
// ============================================================
// TEMPEL ke app/Config/Routes.php (di bawah $routes->get('/', ...))
// ============================================================

// Halaman login/register web bawaan Shield (opsional, untuk admin / web)
service('auth')->routes($routes);

// ---------- API untuk aplikasi Android ----------
$routes->group('api', ['namespace' => 'App\Controllers\Api'], static function ($routes) {
    // Publik
    $routes->post('register', 'AuthController::register');
    $routes->post('login', 'AuthController::login');

    // Wajib access token Shield (header: Authorization: Bearer <token>)
    $routes->group('', ['filter' => 'tokens'], static function ($routes) {
        $routes->post('logout', 'AuthController::logout');
        $routes->get('profile', 'AuthController::profile');
        $routes->post('business', 'AuthController::saveBusiness');

        $routes->get('dashboard', 'DashboardController::index');

        $routes->get('transactions', 'TransactionController::index');
        $routes->post('transactions', 'TransactionController::create');
        $routes->delete('transactions/(:num)', 'TransactionController::delete/$1');

        // ----- Piutang (utang pelanggan) -----
        $routes->get('receivables', 'ReceivableController::index');
        $routes->post('receivables', 'ReceivableController::create');
        $routes->get('receivables/(:num)', 'ReceivableController::show/$1');
        $routes->post('receivables/(:num)/pay', 'ReceivableController::pay/$1');
        $routes->delete('receivables/(:num)', 'ReceivableController::delete/$1');

        // ----- Tabungan -----
        $routes->get('savings', 'SavingController::index');
        $routes->post('savings', 'SavingController::create');
        $routes->delete('savings/(:num)', 'SavingController::delete/$1');
    });
});
