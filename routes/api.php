<?php

use App\Http\Controllers\Api\ApiController;
use App\Http\Controllers\Api\CatalogController;
use App\Http\Controllers\Api\DonationController;
use App\Http\Controllers\Api\NotificationController;
use App\Http\Controllers\Api\PremiumController;
use Illuminate\Support\Facades\Route;

Route::prefix('v1')->group(function () {
    // Authentication Routes
    Route::post('/auth/login', [ApiController::class, 'login']);
    Route::post('/auth/register', [ApiController::class, 'register']);

    Route::middleware('auth:sanctum')->group(function () {
        Route::get('/auth/user', [ApiController::class, 'user']);
        Route::post('/auth/logout', [ApiController::class, 'logout']);
        Route::post('/settings', [ApiController::class, 'updateSettings']);
        Route::post('/banners', [ApiController::class, 'updateBanners']);

        // Noor+ Premium Ad-Free Subscription Endpoints
        Route::get('/premium/my', [PremiumController::class, 'myStatus']);
        Route::post('/premium/subscribe', [PremiumController::class, 'subscribe']);
    });

    // Mobile App Public Read Routes (Protected by EnsureMobileClient HMAC Guard)
    Route::get('/prayer-times', [ApiController::class, 'prayerTimes']);
    Route::get('/banners', [ApiController::class, 'banners']);
    Route::get('/settings', [ApiController::class, 'getSettings']);
    Route::get('/premium/plans', [PremiumController::class, 'plans']);

    // Donation & Campaign API Routes
    Route::get('/campaigns', [DonationController::class, 'campaigns']);
    Route::get('/campaigns/{id}', [DonationController::class, 'campaignDetail']);
    Route::post('/donations', [DonationController::class, 'store']);
    Route::get('/donations/my', [DonationController::class, 'userDonations']);
    Route::get('/donations/{code}', [DonationController::class, 'show']);

    // Syariah Catalog & Orders API Routes
    Route::get('/catalog', [CatalogController::class, 'index']);
    Route::get('/catalog/orders/my', [CatalogController::class, 'myOrders']);
    Route::post('/catalog/orders', [CatalogController::class, 'createOrder']);
    Route::get('/catalog/{id}', [CatalogController::class, 'show']);

    // Hybrid Push Notifications & Broadcast Sync API Routes
    Route::post('/notifications/register-token', [NotificationController::class, 'registerToken']);
    Route::get('/notifications/pending', [NotificationController::class, 'pending']);

    // Hybrid Push Notifications & Broadcast Sync API Routes
    Route::post('/notifications/register-token', [\App\Http\Controllers\Api\NotificationController::class, 'registerToken']);
    Route::get('/notifications/pending', [\App\Http\Controllers\Api\NotificationController::class, 'pending']);
});
